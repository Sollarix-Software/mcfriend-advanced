package net.donila.friend.skills;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.platform.Platform;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/** Чужие вещи хранятся отдельно от расходников, с UUID исходного владельца. */
public final class FriendshipLoot {
    public interface Origin {
        void mcfriendMark(UUID owner);
        UUID mcfriendOrigin();
    }

    private UUID owner;
    private BlockPos death;
    private long until;
    private final ItemStack[] saved = { ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY };

    public static UUID origin(ItemEntity drop) {
        return drop instanceof Origin ? ((Origin) drop).mcfriendOrigin() : null;
    }

    static boolean enabled() {
        Platform p = Platform.get();
        return FriendshipProgress.learned(FriendshipRules.LOOT_GUARD)
            && FriendshipRules.lootGuardAllowed(p.isModLoaded("corpse") || p.isModLoaded("gravestone")
                || p.isModLoaded("tombstone") || p.isModLoaded("gravestones") || p.isModLoaded("simpletomb")
                || p.isModLoaded("universal_graves") || p.isModLoaded("yigd"));
    }

    public static void remember(PlayerEntity player, ItemEntity drop) {
        if (!(player.getEntityWorld() instanceof ServerWorld) || !enabled() || !(drop instanceof Origin)) return;
        UUID id = player.getUuid();
        ((Origin) drop).mcfriendMark(id);
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        for (BoryaEntity who : world.getEntitiesByClass(BoryaEntity.class, player.getBoundingBox().expand(48),
                b -> b.isAlive() && !b.inFaint() && b.distanceTo(player) <= 48 && !b.refusesHelp(player))) {
            UUID homeOwner = who.home().home() == null ? null : who.home().home().whose();
            if (homeOwner != null && !id.equals(homeOwner)) continue;
            if (homeOwner == null && !id.equals(who.friendshipState().lastOwner)) continue;
            FriendshipLoot loot = who.friendshipState().loot;
            if (loot.owner != null && !loot.owner.equals(id)) continue;
            loot.owner = id;
            loot.death = player.getBlockPos();
            loot.until = world.getTime() + FriendshipRules.LOOT_GUARD_TICKS;
        }
    }

    public BlockPos target(BoryaEntity who) {
        if (death == null) return null;
        if (who.getEntityWorld().getTime() >= until || !enabled()) finish();
        return death;
    }

    private void finish() {
        death = null;
        for (ItemStack stack : saved) if (!stack.isEmpty()) return;
        owner = null;
    }

    public void guard(BoryaEntity who) {
        if (target(who) == null || who.age % 10 != 0) return;
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        Box area = new Box(death).expand(5);
        if (!world.getChunkManager().isChunkLoaded(death.getX() >> 4, death.getZ() >> 4)) return;
        boolean danger = world.getEntitiesByClass(HostileEntity.class, area, HostileEntity::isAlive).size() >= 2;
        for (BlockPos pos : BlockPos.iterate(death.add(-2, -1, -2), death.add(2, 1, 2))) {
            if (world.getBlockState(pos).isOf(Blocks.CACTUS) || world.getBlockState(pos).isOf(Blocks.FIRE)
                || world.getBlockState(pos).isOf(Blocks.LAVA)) { danger = true; break; }
        }
        for (ItemEntity drop : world.getEntitiesByClass(ItemEntity.class, area, e -> owner.equals(origin(e)))) {
            if (who.distanceTo(drop) > 3.0F || !drop.isOnGround()) continue;
            if (danger) rescue(drop);
            else if (drop.getItemAge() > 5000) ((net.donila.friend.mixin.ItemAgeAccess) drop).mcfriendAge(5000);
        }
    }

    public void rescue(ItemEntity drop) {
        if (owner == null || !owner.equals(origin(drop)) || !drop.isAlive()) return;
        ItemStack rest = drop.getStack().copy();
        for (int i = 0; i < saved.length && !rest.isEmpty(); i++) {
            if (saved[i].isEmpty()) saved[i] = rest.split(Math.min(rest.getCount(), rest.getMaxCount()));
            else if (BoryaSack.canMerge(saved[i], rest)) {
                int move = Math.min(rest.getCount(), saved[i].getMaxCount() - saved[i].getCount());
                if (move > 0) {
                    saved[i].increment(move);
                    rest.decrement(move);
                }
            }
        }
        if (rest.isEmpty()) drop.remove();
        else if (rest.getCount() < drop.getStack().getCount()) drop.setStack(rest);
    }

    public boolean returnTo(BoryaEntity who, PlayerEntity player) {
        if (!player.getUuid().equals(owner) || !player.isAlive() || player.isSpectator()
                || player.getEntityWorld() != who.getEntityWorld() || who.distanceTo(player) > 5.0F) return false;
        boolean handled = false;
        for (ItemStack stack : saved) {
            if (stack.isEmpty()) continue;
            handled = true;
            player.inventory.insertStack(stack);
        }
        finish();
        return handled;
    }

    public void release(BoryaEntity who) {
        for (int i = 0; i < saved.length; i++) {
            if (!saved[i].isEmpty() && who.dropStack(saved[i].copy()) != null) saved[i] = ItemStack.EMPTY;
        }
        finish();
    }

    public void write(NbtCompound tag) {
        if (owner == null) return;
        tag.putUuid("RescueOwner", owner);
        if (death != null) {
            tag.putLong("RescueAt", death.asLong());
            tag.putLong("RescueUntil", until);
        }
        for (int i = 0; i < saved.length; i++)
            if (!saved[i].isEmpty()) tag.put("RescueSlot" + i, saved[i].writeNbt(new NbtCompound()));
    }

    public void read(NbtCompound tag) {
        owner = tag.containsUuid("RescueOwner") ? tag.getUuid("RescueOwner") : null;
        death = owner != null && tag.contains("RescueAt") ? BlockPos.fromLong(tag.getLong("RescueAt")) : null;
        until = tag.getLong("RescueUntil");
        for (int i = 0; i < saved.length; i++)
            saved[i] = tag.contains("RescueSlot" + i) ? ItemStack.fromNbt(tag.getCompound("RescueSlot" + i)) : ItemStack.EMPTY;
    }
}
