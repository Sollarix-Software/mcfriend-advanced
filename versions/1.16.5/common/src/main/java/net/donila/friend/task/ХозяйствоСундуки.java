package net.donila.friend.task;

import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.shim.Stacks;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

/** Общие проверки, работа с мешком и добор расходников из сундуков для хозяйства (1.16.5). */
final class ХозяйствоСундуки {
    static final int СЛОТОВ_МЕШКА = 27;

    private ХозяйствоСундуки() {
    }

    static boolean можноРаботать(BoryaEntity who) {
        return who.isAlive()
            && !who.погиб()
            && !who.вОбмороке()
            && !who.isSleeping()
            && !who.isTouchingWater()
            && !who.ordered()
            && !who.дерётсяСейчас()
            && !who.удираетСейчас()
            && !Tiredness.отдыхает(who);
    }

    static PlayerEntity игрокРядом(BoryaEntity who, double даль) {
        return who.getEntityWorld().getClosestPlayer(
            who.getX(),
            who.getY(),
            who.getZ(),
            даль,
            кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive()
        );
    }

    static BlockPos центр(BoryaEntity who) {
        PlayerEntity рядом = игрокРядом(who, 24.0);
        if (рядом != null) {
            return рядом.getBlockPos();
        }
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && who.уДома()) {
            return new BlockPos(дом.x(), (double)Math.round(who.getY()), дом.z());
        }
        return null;
    }

    static boolean естьВМешке(BoryaEntity who, Predicate<ItemStack> фильтр) {
        return найтиСлотВМешке(who.bag(), фильтр, true) >= 0;
    }

    static int сколькоВМешке(BoryaEntity who, Predicate<ItemStack> фильтр) {
        Inventory bag = who.bag();
        int всего = 0;
        for (int i = 0; i < bag.size(); i++) {
            ItemStack s = bag.getStack(i);
            if (!s.isEmpty() && фильтр.test(s)) {
                всего += s.getCount();
            }
        }
        return всего;
    }

    static ItemStack первыйВМешке(BoryaEntity who, Predicate<ItemStack> фильтр) {
        int slot = найтиСлотВМешке(who.bag(), фильтр, true);
        return slot >= 0 ? who.bag().getStack(slot) : ItemStack.EMPTY;
    }

    static boolean тратитьРасходник(BoryaEntity who, Predicate<ItemStack> фильтр, int сколько) {
        Inventory bag = who.bag();
        int осталось = сколько;
        for (int i = 0; i < СЛОТОВ_МЕШКА && i < bag.size() && осталось > 0; i++) {
            ItemStack s = bag.getStack(i);
            if (!s.isEmpty() && фильтр.test(s)) {
                int взять = Math.min(s.getCount(), осталось);
                s.decrement(взять);
                if (s.isEmpty()) {
                    bag.setStack(i, ItemStack.EMPTY);
                } else {
                    bag.setStack(i, s);
                }
                осталось -= взять;
            }
        }
        if (осталось < сколько) {
            bag.markDirty();
        }
        return осталось == 0;
    }

    static void износитьИнструмент(BoryaEntity who, Predicate<ItemStack> фильтр) {
        Inventory bag = who.bag();
        int slot = найтиСлотВМешке(bag, фильтр, true);
        if (slot < 0) {
            return;
        }
        ItemStack stack = bag.getStack(slot);
        stack.damage(1, who, e -> {});
        if (stack.isEmpty()) {
            bag.setStack(slot, ItemStack.EMPTY);
        }
        bag.markDirty();
    }

    static BlockPos найтиСундук(BoryaEntity who, ServerWorld мир, Predicate<ItemStack> фильтр) {
        HomeMemory.Дом дом = who.дом().дом();
        BlockPos центр = дом != null ? new BlockPos(дом.x(), who.getY(), дом.z()) : who.getBlockPos();
        int радиус = дом != null ? 24 : 16;
        int минY = дом != null ? дом.низ() - 1 : MathHelper.floor(who.getY()) - 4;
        int максY = дом != null ? дом.верх() + 1 : MathHelper.floor(who.getY()) + 4;

        BlockPos лучший = null;
        double ближе = 32.0 * 32.0;
        for (BlockPos p : BlockPos.iterate(
            центр.getX() - радиус, минY, центр.getZ() - радиус,
            центр.getX() + радиус, максY, центр.getZ() + радиус
        )) {
            if (!мир.isChunkLoaded(p)) {
                continue;
            }
            BlockState st = мир.getBlockState(p);
            if (!(st.getBlock() instanceof ChestBlock) && !(st.getBlock() instanceof BarrelBlock)) {
                continue;
            }
            if (Box.trapped((World)мир, p) || (дом != null && !BoryaBed.вДоме(дом, p))) {
                continue;
            }
            double d = who.getPos().squaredDistanceTo(Vec3d.ofCenter((Vec3i)p));
            if (d < ближе) {
                Inventory ящик = Box.at((World)мир, p);
                if (ящик != null && Box.has(ящик, фильтр)) {
                    лучший = p.toImmutable();
                    ближе = d;
                }
            }
        }
        return лучший;
    }

    static int взятьИзЯщика(BoryaEntity who, Inventory ящик, Predicate<ItemStack> фильтр, int макс) {
        return Box.move(ящик, who.bag(), фильтр, макс);
    }

    static void положитьДроп(BoryaEntity who, List<ItemStack> лут) {
        for (ItemStack s : лут) {
            положитьВещь(who, s);
        }
    }

    static void положитьВещь(BoryaEntity who, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStack остаток = stack.copy();
        Inventory bag = who.bag();
        for (int i = 0; i < СЛОТОВ_МЕШКА && i < bag.size() && !остаток.isEmpty(); i++) {
            ItemStack там = bag.getStack(i);
            if (!там.isEmpty() && ItemStack.areEqual(там, остаток) && там.getCount() < там.getMaxCount()) {
                int n = Math.min(там.getMaxCount() - там.getCount(), остаток.getCount());
                там.increment(n);
                остаток.decrement(n);
            }
        }
        for (int i = 0; i < СЛОТОВ_МЕШКА && i < bag.size() && !остаток.isEmpty(); i++) {
            if (bag.getStack(i).isEmpty()) {
                int n = Math.min(остаток.getCount(), Math.min(остаток.getMaxCount(), bag.getMaxCountPerStack()));
                bag.setStack(i, Stacks.copyWithCount(остаток, n));
                остаток.decrement(n);
            }
        }
        bag.markDirty();
        if (!остаток.isEmpty()) {
            Toss.подНоги(who, остаток, who.getPos());
        }
    }

    private static int найтиСлотВМешке(Inventory bag, Predicate<ItemStack> фильтр, boolean включаяСлотыИнструментов) {
        int предел = включаяСлотыИнструментов ? bag.size() : Math.min(СЛОТОВ_МЕШКА, bag.size());
        for (int i = 0; i < предел; i++) {
            ItemStack s = bag.getStack(i);
            if (!s.isEmpty() && фильтр.test(s)) {
                return i;
            }
        }
        return -1;
    }
}
