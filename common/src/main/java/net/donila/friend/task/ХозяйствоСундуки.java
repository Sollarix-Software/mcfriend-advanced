package net.donila.friend.task;

import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Общие проверки, работа с мешком и добор расходников из сундуков для хозяйства. */
final class ХозяйствоСундуки {
    static final int СЛОТОВ_МЕШКА = 27;

    private ХозяйствоСундуки() {
    }

    static boolean можноРаботать(BoryaEntity who) {
        return who.isAlive()
            && !who.погиб()
            && !who.вОбмороке()
            && !who.isSleeping()
            && !who.isInWater()
            && !who.ordered()
            && !who.дерётсяСейчас()
            && !who.удираетСейчас()
            && !Tiredness.отдыхает(who);
    }

    static Player игрокРядом(BoryaEntity who, double даль) {
        return who.level().getNearestPlayer(
            who.getX(),
            who.getY(),
            who.getZ(),
            даль,
            кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive()
        );
    }

    static BlockPos центр(BoryaEntity who) {
        Player рядом = игрокРядом(who, 24.0);
        if (рядом != null) {
            return рядом.blockPosition();
        }
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && who.уДома()) {
            return BlockPos.containing(дом.x(), Math.round(who.getY()), дом.z());
        }
        return null;
    }

    static boolean естьВМешке(BoryaEntity who, Predicate<ItemStack> фильтр) {
        return найтиСлотВМешке(who.bag(), фильтр, true) >= 0;
    }

    static int сколькоВМешке(BoryaEntity who, Predicate<ItemStack> фильтр) {
        Container bag = who.bag();
        int всего = 0;
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack s = bag.getItem(i);
            if (!s.isEmpty() && фильтр.test(s)) {
                всего += s.getCount();
            }
        }
        return всего;
    }

    static ItemStack первыйВМешке(BoryaEntity who, Predicate<ItemStack> фильтр) {
        int slot = найтиСлотВМешке(who.bag(), фильтр, true);
        return slot >= 0 ? who.bag().getItem(slot) : ItemStack.EMPTY;
    }

    static boolean тратитьРасходник(BoryaEntity who, Predicate<ItemStack> фильтр, int сколько) {
        Container bag = who.bag();
        int осталось = сколько;
        for (int i = 0; i < СЛОТОВ_МЕШКА && i < bag.getContainerSize() && осталось > 0; i++) {
            ItemStack s = bag.getItem(i);
            if (!s.isEmpty() && фильтр.test(s)) {
                int взять = Math.min(s.getCount(), осталось);
                s.shrink(взять);
                if (s.isEmpty()) {
                    bag.setItem(i, ItemStack.EMPTY);
                } else {
                    bag.setItem(i, s);
                }
                осталось -= взять;
            }
        }
        if (осталось < сколько) {
            bag.setChanged();
        }
        return осталось == 0;
    }

    static void износитьИнструмент(BoryaEntity who, Predicate<ItemStack> фильтр) {
        Container bag = who.bag();
        int slot = найтиСлотВМешке(bag, фильтр, true);
        if (slot < 0) {
            return;
        }
        ItemStack stack = bag.getItem(slot);
        stack.hurtAndBreak(1, who, EquipmentSlot.MAINHAND);
        if (stack.isEmpty()) {
            bag.setItem(slot, ItemStack.EMPTY);
        }
        bag.setChanged();
    }

    static BlockPos найтиСундук(BoryaEntity who, ServerLevel мир, Predicate<ItemStack> фильтр) {
        HomeMemory.Дом дом = who.дом().дом();
        BlockPos центр = дом != null ? BlockPos.containing(дом.x(), who.getY(), дом.z()) : who.blockPosition();
        int радиус = дом != null ? 24 : 16;
        int минY = дом != null ? дом.низ() - 1 : Mth.floor(who.getY()) - 4;
        int максY = дом != null ? дом.верх() + 1 : Mth.floor(who.getY()) + 4;

        BlockPos лучший = null;
        double ближе = 32.0 * 32.0;
        for (BlockPos p : BlockPos.betweenClosed(
            центр.getX() - радиус, минY, центр.getZ() - радиус,
            центр.getX() + радиус, максY, центр.getZ() + радиус
        )) {
            if (!мир.isLoaded(p)) {
                continue;
            }
            BlockState st = мир.getBlockState(p);
            if (!(st.getBlock() instanceof ChestBlock) && !(st.getBlock() instanceof BarrelBlock)) {
                continue;
            }
            if (Box.trapped(мир, p) || (дом != null && !BoryaBed.вДоме(дом, p))) {
                continue;
            }
            double d = who.distanceToSqr(Vec3.atCenterOf(p));
            if (d < ближе) {
                Container ящик = Box.at(мир, p);
                if (ящик != null && Box.has(ящик, фильтр)) {
                    лучший = p.immutable();
                    ближе = d;
                }
            }
        }
        return лучший;
    }

    static int взятьИзЯщика(BoryaEntity who, Container ящик, Predicate<ItemStack> фильтр, int макс) {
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
        if (who.bag() instanceof SimpleContainer sc) {
            остаток = sc.addItem(остаток);
        } else {
            Container bag = who.bag();
            for (int i = 0; i < СЛОТОВ_МЕШКА && i < bag.getContainerSize() && !остаток.isEmpty(); i++) {
                ItemStack там = bag.getItem(i);
                if (там.isEmpty()) {
                    bag.setItem(i, остаток.copy());
                    остаток = ItemStack.EMPTY;
                } else if (ItemStack.isSameItemSameComponents(там, остаток) && там.getCount() < там.getMaxStackSize()) {
                    int n = Math.min(там.getMaxStackSize() - там.getCount(), остаток.getCount());
                    там.grow(n);
                    остаток.shrink(n);
                }
            }
            bag.setChanged();
        }
        if (!остаток.isEmpty()) {
            Toss.подНоги(who, остаток, who.position());
        }
    }

    private static int найтиСлотВМешке(Container bag, Predicate<ItemStack> фильтр, boolean включаяСлотыИнструментов) {
        int предел = включаяСлотыИнструментов ? bag.getContainerSize() : Math.min(СЛОТОВ_МЕШКА, bag.getContainerSize());
        for (int i = 0; i < предел; i++) {
            ItemStack s = bag.getItem(i);
            if (!s.isEmpty() && фильтр.test(s)) {
                return i;
            }
        }
        return -1;
    }
}
