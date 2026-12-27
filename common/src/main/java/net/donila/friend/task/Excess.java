package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.phys.Vec3;

public final class Excess {
    public static final int ROW = 9;
    static final double FOOD_ONESELF = 10.0;
    static final int SIMPLE = 0;
    static final int WITH_BEAST = 1;
    static final int STOCK = 2;
    static final int OTHER_STUFF = 3;
    static final int NEVER = -1;

    private Excess() {
    }

    public static int[] own(BoryaEntity who) {
        Container sack = who.bag();
        int[] own = new int[27];
        List<Integer> food = new ArrayList<>();

        for (int i = 0; i < 27; i++) {
            ItemStack s = sack.getItem(i);
            if (!s.isEmpty()) {
                if (yourOrNeed(who, s)) {
                    own[i] = s.getCount();
                } else if (Eat.maySelf(s)) {
                    food.add(i);
                }
            }
        }

        food.sort((a, b) -> Double.compare(Food.restores(sack.getItem(a)), Food.restores(sack.getItem(b))));
        double gathered = 0.0;

        for (int i : food) {
            if (gathered >= 10.0) {
                break;
            }

            ItemStack s = sack.getItem(i);
            double give = Math.max(0.1, Food.restores(s));
            int must = Math.min(s.getCount(), (int)Math.ceil((10.0 - gathered) / give));
            own[i] = must;
            gathered += must * give;
        }

        return own;
    }

    static boolean yourOrNeed(BoryaEntity who, ItemStack s) {
        if (s.is(ItemTags.BEDS)) {
            return true;
        } else if (who.firewood() != null && s.is(ItemTags.LOGS)) {
            return true;
        } else {
            return !WoodenThings.mines2() || !WoodenThings.ownTree(s) && !IronThings.own(who, s)
                ? who.underGround().existsYour() && Underground.ore2(s)
                : true;
        }
    }

    public static int place(BoryaEntity who) {
        int[] own = own(who);
        int n = 0;

        for (int i = 0; i < 27; i++) {
            if (who.bag().getItem(i).getCount() > own[i]) {
                n++;
            }
        }

        return n;
    }

    public static boolean packed(BoryaEntity who) {
        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
            if (who.bag().getItem(i).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    static int tier(ItemStack s) {
        if (s.has(DataComponents.FOOD) || Valuables.mark(s) != null || s.is(ItemTags.BEDS)) {
            return -1;
        } else if (s.is(Items.GRAVEL)
            || s.is(Items.SAND)
            || s.is(Items.RED_SAND)
            || s.is(Items.FLINT)
            || s.is(ItemTags.SAPLINGS)
            || s.is(Items.STICK)
            || s.is(ItemTags.VILLAGER_PLANTABLE_SEEDS)
            || s.is(Items.WHEAT_SEEDS)
            || BoryaSack.block(s)
            || s.is(Items.COBBLED_DEEPSLATE)
            || s.is(Items.ANDESITE)
            || s.is(Items.DIORITE)
            || s.is(Items.GRANITE)
            || s.is(Items.TUFF)
            || s.is(Items.NETHERRACK)
            || s.is(Items.DEAD_BUSH)
            || s.is(Items.SHORT_GRASS)
            || s.is(Items.FERN)
            || s.is(Items.CLAY_BALL)
            || s.is(Items.STONE)) {
            return 0;
        } else if (s.is(Items.LEATHER) || s.is(Items.FEATHER) || s.is(ItemTags.WOOL)) {
            return 1;
        } else {
            return !(s.getItem() instanceof ArmorItem) && BoryaSack.own2(s) < 0 && !s.is(ItemTags.SHOVELS) ? 3 : 2;
        }
    }

    public static ItemStack tossed(BoryaEntity who) {
        Container sack = who.bag();
        int[] own = own(who);
        int best = -1;
        int tierBest = Integer.MAX_VALUE;

        for (int i = 0; i < 27; i++) {
            ItemStack s = sack.getItem(i);
            if (!s.isEmpty() && own[i] <= 0 && !who.tasks().reservesCarcass(s)) {
                int with = tier(s);
                if (with != -1 && (with < tierBest || with == tierBest && s.getCount() < sack.getItem(best).getCount())) {
                    best = i;
                    tierBest = with;
                }
            }
        }

        if (best < 0) {
            return ItemStack.EMPTY;
        }

        ItemStack what = sack.getItem(best).copy();
        sack.setItem(best, ItemStack.EMPTY);
        sack.setChanged();
        Vec3 gaze = who.getLookAngle();
        Vec3 aside = new Vec3(-gaze.z, 0.0, gaze.x);
        Vec3 whereTo = aside.lengthSqr() < 1.0E-4 ? who.position().add(1.3, 0.0, 0.0) : who.position().add(aside.normalize().scale(1.3));
        Toss.underFeet(who, what, whereTo);
        return what;
    }

    public static BlockPos chest(BoryaEntity who, ServerLevel world3, double far) {
        return chest(who, world3, far, pos -> true);
    }

    static BlockPos chest(BoryaEntity who, ServerLevel world3, double far, java.util.function.Predicate<BlockPos> candidate) {
        return chest(who, world3, far, candidate, excess(who));
    }

    private static BlockPos chest(BoryaEntity who, ServerLevel world3, double far,
                                  java.util.function.Predicate<BlockPos> candidate, List<ItemStack> excess) {
        HomeMemory.Home home = who.home().home();
        if (home != null && !(Math.hypot(who.getX() - home.x(), who.getZ() - home.z()) > far + 24.0)) {
            if (excess.isEmpty()) {
                return null;
            }

            int cx = Mth.floor(home.x());
            int cz = Mth.floor(home.z());
            BlockPos best2 = null;
            double nearest = far * far;
            int bestRank = -1;

            for (BlockPos p : stockPositions(world3, cx, cz)) {
                if (!candidate.test(p)) continue;
                if (!world3.isLoaded(p) || !BoryaBed.inHome(home, p) || Box.trapped(world3, p)) continue;
                boolean meatStock = Butchercraft.meatStock(world3, p);
                if (storage(who, world3, p, meatStock)) {
                    double d = who.distanceToSqr(Vec3.atCenterOf(p));
                    if (d <= far * far) {
                        Container boxN = Box.at(world3, who.home().home(), p);
                        if (boxN == null) continue;
                        for (ItemStack stack : excess) {
                            if (!placeExists(boxN, List.of(stack), meatStock)) continue;
                            int rank = rank(who, p, boxN, stack);
                            if (rank > bestRank || rank == bestRank && d < nearest) {
                                bestRank = rank;
                                best2 = p.immutable();
                                nearest = d;
                            }
                        }
                    }
                }
            }

            return best2;
        } else {
            return null;
        }
    }

    static List<BlockPos> stockPositions(ServerLevel level, int x, int z) {
        List<BlockPos> positions = new ArrayList<>();
        for (int cx = (x - 24) >> 4; cx <= (x + 24) >> 4; cx++) {
            for (int cz = (z - 24) >> 4; cz <= (z + 24) >> 4; cz++) {
                var chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk != null) positions.addAll(chunk.getBlockEntities().keySet());
            }
        }
        return positions;
    }

    static int rank(BoryaEntity who, BlockPos pos, Container box, ItemStack stack) {
        if (net.donila.friend.box.HomeStorage.origin(who, pos, stack)) return 3;
        int result = 0;
        for (int i = 0; i < box.getContainerSize(); i++) {
            ItemStack other = box.getItem(i);
            if (other.isEmpty()) continue;
            if (ItemStack.isSameItemSameComponents(stack, other)) return 2;
            if (category(stack) == category(other)) result = 1;
        }
        return result;
    }

    private static int category(ItemStack stack) {
        if (stack.has(DataComponents.FOOD)) return 1;
        if (stack.is(ItemTags.LOGS) || stack.is(ItemTags.PLANKS) || stack.is(ItemTags.SAPLINGS)) return 2;
        if (Underground.ore2(stack)) return 3;
        if (stack.isDamageableItem()) return 4;
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem) return 5;
        return 6;
    }

    static List<ItemStack> excess(BoryaEntity who) {
        Container sack = who.bag();
        int[] own = own(who);
        List<ItemStack> all = new ArrayList<>();

        boolean overflow = ((BoryaSack) who.bag()).hasOverflow();
        int slots = net.donila.friend.skills.BoryaSkills.bagSlots();
        for (int i = overflow ? slots : 0; i < (overflow ? 27 : slots); i++) {
            ItemStack s = sack.getItem(i);
            if (s.getCount() > (overflow ? 0 : own[i]) && !who.tasks().reservesCarcass(s)) {
                all.add(s.copyWithCount(s.getCount() - (overflow ? 0 : own[i])));
            }
        }

        return all;
    }

    static boolean placeExists(Container boxN, List<ItemStack> what, boolean meatStock) {
        for (int i = 0; i < boxN.getContainerSize(); i++) {
            ItemStack there2 = boxN.getItem(i);

            for (ItemStack s : what) {
                if (!accepts(s, meatStock)) continue;
                if (there2.isEmpty()
                    ? boxN.canPlaceItem(i, s)
                    : ItemStack.isSameItemSameComponents(there2, s) && there2.getCount() < there2.getMaxStackSize() && boxN.canPlaceItem(i, s)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean accepts(ItemStack stack, boolean meatStock) {
        return !Butchercraft.option("meatStock") || meatStock == Butchercraft.meat(stack);
    }

    static boolean hasMeatToStore(BoryaEntity who) {
        return Butchercraft.option("meatStock") && excess(who).stream().anyMatch(Butchercraft::meat);
    }

    public static int placed2(BoryaEntity who, Container boxN) {
        return placed2(who, boxN, false, null, 0);
    }

    static int placed2(BoryaEntity who, Container boxN, boolean meatStock, BlockPos target, double far) {
        Container sack = who.bag();
        int[] own = own(who);
        int placed = 0;

        boolean overflow = ((BoryaSack) who.bag()).hasOverflow();
        int slots = net.donila.friend.skills.BoryaSkills.bagSlots();
        for (int i = overflow ? slots : 0; i < (overflow ? 27 : slots); i++) {
            ItemStack s = sack.getItem(i);
            int excess = s.getCount() - (overflow ? 0 : own[i]);
            if (excess > 0 && !who.tasks().reservesCarcass(s) && accepts(s, meatStock)) {
                if (target != null && who.level() instanceof ServerLevel level) {
                    BlockPos best = chest(who, level, far, p -> !overflow || who.inventory().reachable(level, p), List.of(s));
                    if (best == null || !best.equals(target) && !net.donila.friend.box.HomeStorage.other(level, target).equals(best)) continue;
                }
                ItemStack parts2 = s.copyWithCount(excess);
                int lay = excess - inBoxN(boxN, parts2).getCount();
                if (lay > 0) {
                    s.shrink(lay);
                    placed += lay;
                    if (s.isEmpty()) {
                        sack.setItem(i, ItemStack.EMPTY);
                    }
                }
            }
        }

        sack.setChanged();
        boxN.setChanged();
        return placed;
    }

    static ItemStack inBoxN(Container boxN, ItemStack s) {
        for (int i = 0; i < boxN.getContainerSize() && !s.isEmpty(); i++) {
            ItemStack there2 = boxN.getItem(i);
            if (!there2.isEmpty() && ItemStack.isSameItemSameComponents(there2, s) && there2.getCount() < there2.getMaxStackSize() && boxN.canPlaceItem(i, s)) {
                int space = Math.min(there2.getMaxStackSize(), boxN.getMaxStackSize()) - there2.getCount();
                if (space <= 0) continue;
                int n = Math.min(space, s.getCount());
                there2.grow(n);
                s.shrink(n);
            }
        }

        for (int i = 0; i < boxN.getContainerSize() && !s.isEmpty(); i++) {
            if (boxN.getItem(i).isEmpty() && boxN.canPlaceItem(i, s)) {
                int n = Math.min(s.getCount(), Math.min(s.getMaxStackSize(), boxN.getMaxStackSize()));
                boxN.setItem(i, s.copyWithCount(n));
                s.shrink(n);
            }
        }

        return s;
    }

    // Куда можно разгрузиться: сундук, мясной склад Butchercraft или бочка, но бочка - только когда мешок
    // не переполнен. chest() выбирает, а whole() проверяет выбранное по этому одному правилу: раньше whole()
    // бочку не пускал, «идёт разгрузиться» кончалось сразу и бралось снова, а Боря с полным мешком не брал еду.
    static boolean storage(BoryaEntity who, ServerLevel world3, BlockPos p, boolean meatStock) {
        return meatStock
            || world3.getBlockState(p).getBlock() instanceof ChestBlock
            || !who.hasBagOverflow() && world3.getBlockState(p).getBlock() instanceof BarrelBlock;
    }

    static boolean whole(BoryaEntity who, ServerLevel world3, BlockPos p) {
        return p != null && net.donila.friend.box.HomeStorage.allowed(world3, p, who.home().home()) && storage(who, world3, p, Butchercraft.meatStock(world3, p));
    }

    static boolean needDoes(BoryaEntity who, ItemEntity e) {
        ItemStack s = e.getItem();
        return s.has(DataComponents.FOOD) || s.is(ItemTags.LOGS) || Underground.ore2(s) || e.getOwner() == who;
    }
}
