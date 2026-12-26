package net.donila.friend.task;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** A single visit to a placed, explicitly shared inventory. Never exposes mutable mod slots. */
public final class StorageVisit implements Task {
    public interface Adapter {
        boolean supports(ServerLevel level, BlockPos pos);
        int take(BoryaEntity who, ServerPlayer player, BlockPos pos, Predicate<ItemStack> wanted, int limit);
        int put(BoryaEntity who, ServerPlayer player, BlockPos pos, int slot, int limit);
    }
    private static Adapter adapter;
    public static void register(Adapter backend) { adapter = backend; }

    public static boolean supported(ServerLevel level, BlockPos pos) {
        return adapter != null && level.isLoaded(pos) && adapter.supports(level, pos);
    }

    private static final String FOLDER = Wheel.HOME_FOLDER + "/Склад…";
    private BlockEntity selected;
    private UUID owner;
    private String job;
    private int deadline;
    private int trip = -1;

    public void actions(List<WheelShow.Answer> answers, ServerPlayer player, BoryaEntity who, BlockPos pos) {
        if (selected != null || !who.allowsControl(player) || !supported(player.serverLevel(), pos)
                || !HomeStorage.allowed(player.serverLevel(), pos, who.home().home())) return;
        answers.add(new WheelShow.Answer("stock_food", "Взять еду", true, "", FOLDER));
        answers.add(new WheelShow.Answer("stock_tool", "Взять инструмент", true, "", FOLDER));
        answers.add(new WheelShow.Answer("stock_blocks", "Взять блоки", true, "", FOLDER));
        answers.add(new WheelShow.Answer("stock_deposit", "Разгрузить мешок", true, "", FOLDER));
    }

    public boolean choose(ServerPlayer player, BoryaEntity who, BlockPos pos, String id) {
        if (HomeStorage.action(player, who.home().home(), pos) == null) return false;
        var options = new java.util.ArrayList<WheelShow.Answer>();
        actions(options, player, who, pos);
        if (options.stream().noneMatch(a -> a.id().equals(id))) return false;
        selected = player.serverLevel().getBlockEntity(pos);
        owner = player.getUUID();
        deadline = who.tickCount + 600;
        job = id;
        return selected != null;
    }

    @Override public String name() { return "идёт на склад"; }
    @Override public int rank() { return 13; }
    @Override public boolean claims(BoryaEntity who) {
        if (selected != null && (who.tickCount > deadline || selected.isRemoved())) end(who);
        return selected != null && HouseholdChests.mayWork(who) && !who.enemy().alert();
    }
    @Override public void begin(BoryaEntity who) {}

    @Override public void tick(BoryaEntity who) {
        if (selected == null || !(who.level() instanceof ServerLevel level)) return;
        BlockPos pos = selected.getBlockPos();
        if (!claims(who) || !(level.getPlayerByUUID(owner) instanceof ServerPlayer player)
            || !who.allowsControl(player) || selected != level.getBlockEntity(pos) || !HomeStorage.allowed(level, pos, who.home().home())) {
            end(who);
            return;
        }
        if (pos.distToCenterSqr(who.position()) > 6.25) {
            if (who.tickCount % 20 == 0 && who.sendTo(pos)) trip = who.trip();
            return;
        }
        Gaze.eye3(who, pos.getCenter());
        int moved = switch (job) {
            case "stock_food" -> adapter.take(who, player, pos, Eat::maySelf, 8);
            case "stock_tool" -> adapter.take(who, player, pos,
                stack -> stack.has(net.minecraft.core.component.DataComponents.TOOL) || stack.is(net.minecraft.world.item.Items.SHEARS), 1);
            case "stock_blocks" -> adapter.take(who, player, pos, BoryaSack::block, 64);
            default -> deposit(player, who, pos);
        };
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("mcfriend.stock.moved", moved), true);
        end(who);
    }

    private static int deposit(ServerPlayer player, BoryaEntity who, BlockPos pos) {
        int[] keep = Excess.own(who);
        int moved = 0;
        int slots = BoryaSkills.bagSlots();
        boolean overflow = who.hasBagOverflow();
        for (int i = overflow ? slots : 0; i < (overflow ? 27 : slots); i++) {
            var stack = who.bag().getItem(i);
            int count = stack.getCount() - (overflow ? 0 : keep[i]);
            if (count > 0 && !who.tasks().reservesCarcass(stack) && !Butchercraft.meat(stack)) {
                moved += adapter.put(who, player, pos, i, count);
            }
        }
        return moved;
    }

    @Override public boolean done(BoryaEntity who) { return selected == null; }
    @Override public void end(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip) who.stop();
        trip = -1;
        selected = null;
        owner = null;
        job = null;
    }
}
