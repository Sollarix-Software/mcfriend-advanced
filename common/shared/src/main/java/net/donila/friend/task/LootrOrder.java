package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModules;
import net.donila.friend.platform.GameCompat;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class LootrOrder implements WheelOrder {
    public interface Access {
        boolean eligible(ServerPlayer player, BlockEntity target);
        Container personal(ServerPlayer player, BlockEntity target);
    }
    private static Access access;
    private static final int RADIUS = 8;
    private static final int MAX_TARGETS = 4;
    private final ArrayDeque<BlockEntity> route = new ArrayDeque<>();
    private final Parcel walk = new Parcel();
    private final List<Cargo> cargo = new ArrayList<>();
    private record Cargo(int slot, ItemStack stack) {}
    private UUID owner;
    private int deadline;
    private int stopAt;

    public static void register(Access adapter) {
        FriendModules.define("lootr", "true");
        access = adapter;
    }

    static LootrOrder create() {
        return access == null ? null : new LootrOrder();
    }

    private static boolean enabled() {
        return access != null && FriendModules.option("lootr", true);
    }

    private static boolean authorized(ServerPlayer player, BoryaEntity who) {
        return enabled() && player.isAlive() && !player.isSpectator() && player.level() == who.level()
            && player.getUUID().equals(FriendshipOwner.ownerId(who)) && !who.refusesHelp(player);
    }

    @Override
    public WheelShow.Answer action(ServerPlayer player, BoryaEntity who) {
        if (owner != null) return owner.equals(player.getUUID())
            ? new WheelShow.Answer("lootr_cancel", "Завершить сбор лута", true, "", "Поручения…") : null;
        if (!authorized(player, who) || who.distanceToSqr(player) > 64) return null;
        return new WheelShow.Answer("lootr_collect", "Собрать мой лут", true, "", "Поручения…");
    }

    @Override
    public boolean choose(ServerPlayer player, BoryaEntity who, String id) {
        var option = action(player, who);
        if (option == null || !option.id().equals(id)) return false;
        if (owner != null) {
            route.clear();
            if (cargo.isEmpty()) end(who);
            return true;
        }
        if (who.enemy().alert() || free(who) < 0) {
            player.displayClientMessage(Component.translatable("mcfriend.lootr.unavailable"), true);
            return false;
        }
        var level = player.serverLevel();
        var center = player.blockPosition();
        List<BlockEntity> found = new ArrayList<>();
        try {
            for (int x = (center.getX()-RADIUS) >> 4; x <= (center.getX()+RADIUS) >> 4; x++) {
                for (int z = (center.getZ()-RADIUS) >> 4; z <= (center.getZ()+RADIUS) >> 4; z++) {
                    var chunk = level.getChunkSource().getChunkNow(x, z);
                    if (chunk == null) continue;
                    for (var be : List.copyOf(chunk.getBlockEntities().values())) {
                        if (be.getBlockPos().distToCenterSqr(player.position()) <= RADIUS * RADIUS
                                && access.eligible(player, be)) found.add(be);
                    }
                }
            }
        } catch (LinkageError | RuntimeException error) {
            disable(error);
            return false;
        }
        found.sort(Comparator.comparingDouble(be -> be.getBlockPos().distToCenterSqr(who.position())));
        found.stream().limit(MAX_TARGETS).forEach(route::addLast);
        if (route.isEmpty()) {
            player.displayClientMessage(Component.translatable("mcfriend.lootr.none"), true);
            return false;
        }
        owner = player.getUUID();
        deadline = who.tickCount + 800;
        stopAt = who.tickCount + 140;
        walk.reset();
        return true;
    }

    @Override public UUID requester() { return owner; }
    @Override public String name() { return "собирает личный лут"; }
    @Override public int rank() { return 16; }
    @Override public boolean claims(BoryaEntity who) {
        if (owner != null && (who.tickCount > deadline || !enabled() || who.enemy().alert())) end(who);
        return owner != null && HouseholdChests.mayWork(who);
    }
    @Override public void begin(BoryaEntity who) {}

    @Override public void tick(BoryaEntity who) {
        if (owner == null || !(who.level() instanceof ServerLevel level)) return;
        if (!(level.getPlayerByUUID(owner) instanceof ServerPlayer player) || !authorized(player, who)
                || who.distanceToSqr(player) > 1024 || !claims(who)) {
            end(who);
            return;
        }
        if (free(who) < 0) route.clear();
        if (route.isEmpty()) {
            if (cargo.isEmpty() || who.distanceToSqr(player) <= 6.25 && who.hasLineOfSight(player)) {
                deliver(who, player);
                end(who);
            } else walk.towardYouDat(who, player.blockPosition(), player.position(), 1);
            return;
        }

        BlockEntity be = route.getFirst();
        BlockPos pos = be.getBlockPos();
        if (who.tickCount <= stopAt && level.isLoaded(pos) && level.getBlockEntity(pos) == be) {
            if (pos.distToCenterSqr(who.position()) > 6.25) {
                walk.toward(who, pos, pos.getCenter(), 1.5);
                return;
            }
            if (Box.visible(level, who.getEyePosition(), pos)) collect(who, player, be);
        }
        route.removeFirst();
        stopAt = who.tickCount + 140;
        if (walk.go2(who)) who.stop();
        walk.reset();
    }

    private static int free(BoryaEntity who) {
        for (int slot = 0; slot < BoryaSkills.bagSlots(); slot++) if (who.bag().getItem(slot).isEmpty()) return slot;
        return -1;
    }

    // Only use empty bag slots, so returning the order never gives away pre-existing items.
    int collect(BoryaEntity who, ServerPlayer player, BlockEntity be) {
        if (!player.getUUID().equals(owner) || !authorized(player, who) || free(who) < 0
                || be.getBlockPos().distToCenterSqr(who.position()) > 6.25) return 0;
        int taken = 0;
        try {
            if (!access.eligible(player, be)) return 0;
            Container personal = access.personal(player, be);
            if (personal == null) return 0;
            for (int i = 0; i < personal.getContainerSize(); i++) {
                int slot = free(who);
                if (slot < 0 || !authorized(player, who) || !access.eligible(player, be) || !personal.stillValid(player)) break;
                ItemStack stack = personal.getItem(i);
                if (stack.isEmpty() || !who.bag().canPlaceItem(slot, stack)) continue;
                ItemStack moved = personal.removeItem(i, Box.capacity(who.bag(), stack));
                if (moved.isEmpty()) continue;
                who.bag().setItem(slot, moved);
                cargo.add(new Cargo(slot, moved.copy()));
                taken += moved.getCount();
            }
            if (taken > 0) personal.setChanged();
        } catch (LinkageError | RuntimeException error) {
            disable(error);
        }
        return taken;
    }

    private static void disable(Throwable error) {
        access = null;
        McFriend.LOGGER.warn("Lootr API unavailable, collection disabled", error);
    }

    void deliver(BoryaEntity who, ServerPlayer player) {
        if (!player.getUUID().equals(owner) || !authorized(player, who)) return;
        int received = 0;
        for (Cargo entry : cargo) {
            var stack = who.bag().getItem(entry.slot);
            if (stack.isEmpty() || !GameCompat.same(stack, entry.stack)) continue;
            var destination = player.getInventory();
            int remaining = Math.min(stack.getCount(), entry.stack.getCount());
            while (remaining > 0) {
                int slot = destination.getSlotWithRemainingSpace(stack);
                if (slot < 0) slot = destination.getFreeSlot();
                if (slot < 0) break;
                var there = destination.getItem(slot);
                int count = Math.min(remaining, Box.capacity(destination, stack) - there.getCount());
                if (count <= 0) break;
                destination.setItem(slot, stack.copyWithCount(there.getCount() + count));
                who.bag().removeItem(entry.slot, count);
                remaining -= count;
                received += count;
            }
            destination.setChanged();
        }
        player.displayClientMessage(Component.translatable("mcfriend.lootr.return", received), true);
        cargo.clear();
    }

    @Override public boolean done(BoryaEntity who) { return owner == null; }
    @Override public void end(BoryaEntity who) {
        if (walk.go2(who)) who.stop();
        walk.reset();
        route.clear();
        cargo.clear();
        owner = null;
    }
}
