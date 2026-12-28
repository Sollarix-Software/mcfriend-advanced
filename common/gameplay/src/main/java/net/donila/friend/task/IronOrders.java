package net.donila.friend.task;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.donila.friend.entity.BoryaEntity;

public abstract class IronOrders {
    public static final int BIT_ARMOR_PIECE = 15;
    private static final Object[] ORDERLY = new Object[]{
        WoodenThings.Thing.SWORD,
        WoodenThings.Thing.PICKAXE,
        WoodenThings.Thing.AXE,
        IronThings.ArmorPiece.CHESTPLATE,
        IronThings.ArmorPiece.LEGGINGS,
        IronThings.ArmorPiece.BOOTS,
        IronThings.ArmorPiece.HELMET,
        IronThings.ArmorPiece.SHIELD,
        WoodenThings.Thing.SHOVEL,
        WoodenThings.Thing.HOE
    };
    private static final Object[] PICKAXE_ORDER = new Object[]{
        WoodenThings.Thing.PICKAXE,
        WoodenThings.Thing.SWORD,
        WoodenThings.Thing.AXE,
        IronThings.ArmorPiece.CHESTPLATE,
        IronThings.ArmorPiece.LEGGINGS,
        IronThings.ArmorPiece.BOOTS,
        IronThings.ArmorPiece.HELMET,
        IronThings.ArmorPiece.SHIELD,
        WoodenThings.Thing.SHOVEL,
        WoodenThings.Thing.HOE
    };
    public static final int TICK_ON_PREP_ITEM_PIECE = 200;

    public static boolean makes() {
        return WoodenThings.mines2() && WoodenThings.ironHowWiggle();
    }

    public static boolean needIron(BoryaEntity who, WoodenThings.Thing in) {
        if (!WoodenThings.can(in, WoodenThings.Tier.IRON)) {
            return false;
        }

        return WoodenThings.needsReplacement(who, in, WoodenThings.Tier.IRON);
    }

    static IronThings.Spread budget(BoryaEntity who, int stored) {
        IronThings.Spread r2 = new IronThings.Spread();
        if (!WoodenThings.ironHowWiggle()) {
            return r2;
        }

        r2.ingot = IronThings.ingotByHim(who);
        r2.raw = IronThings.rawByHim(who);
        r2.inFurnace = who.stockIron().myInFurnace();
        r2.inChest = stored;
        int exists = r2.all2();
        int ingot = r2.ingot;
        boolean grip = true;

        for (Object o : who.ownMine().awaitingPickaxe() ? PICKAXE_ORDER : ORDERLY) {
            int must;
            if (o instanceof WoodenThings.Thing) {
                WoodenThings.Thing in = (WoodenThings.Thing) o;
                if (!needIron(who, in)) {
                    continue;
                }

                must = in.plank2;
                r2.needAll.add(in);
            } else {
                IronThings.ArmorPiece d3 = (IronThings.ArmorPiece)o;
                if (!IronThings.need(who, d3)) {
                    continue;
                }

                must = d3.iron;
                r2.armorPieceAll.add(d3);
            }

            r2.need += must;
            if (grip && exists >= must) {
                exists -= must;
                r2.onPrepGoals += must;
                boolean now2 = ingot >= must;
                if (!now2 && r2.firstWait == 0) {
                    r2.firstWait = must;
                    r2.ingotUnderHerAcc = ingot;
                }

                ingot = now2 ? ingot - must : 0;
                if (o instanceof WoodenThings.Thing) {
                WoodenThings.Thing in = (WoodenThings.Thing) o;
                    r2.goals2.add(in);
                    if (now2) {
                        r2.now2.add(in);
                    }
                } else {
                    r2.armorPiece.add((IronThings.ArmorPiece)o);
                    if (now2) {
                        r2.armorPieceNow.add((IronThings.ArmorPiece)o);
                    }
                }
            } else {
                grip = false;
            }
        }

        return r2;
    }

    public static int mask(IronThings.Spread r2) {
        int mask = 0;

        for (WoodenThings.Thing in : r2.needAll) {
            mask |= new WoodenThings.Order(in, WoodenThings.Tier.IRON).bit();
        }

        for (IronThings.ArmorPiece d3 : r2.armorPieceAll) {
            mask |= d3.bit();
        }

        return mask;
    }

    public static int cornerOnPrep(int ore) {
        return (ore + 7) / 8;
    }

    public static int plankOnPrepSmelter(int ore) {
        return (ore * 2 + 2) / 3;
    }

    static <I> int retain(IronThings.Spread r2, Map<I, Integer> GIVES,
                          java.util.function.Predicate<I> raw, java.util.function.Predicate<I> coal) {
        int mustRaw = Math.max(0, r2.need - r2.ingot - r2.inFurnace);
        int leftBehind = 0;
        int rawLeftBehind = 0;

        for (Entry<I, Integer> e : GIVES.entrySet()) {
            if (mustRaw <= 0) {
                break;
            }

            if (raw.test(e.getKey())) {
                int n = Math.min(e.getValue(), mustRaw);
                e.setValue(e.getValue() - n);
                mustRaw -= n;
                rawLeftBehind += n;
                leftBehind += n;
            }
        }

        int rawAll = Math.min(Math.max(0, r2.need - r2.ingot - r2.inFurnace), r2.raw);
        int coalMust = rawLeftBehind <= 0 && rawAll <= 0 ? 0 : cornerOnPrep(Math.max(rawLeftBehind, rawAll));

        for (Entry<I, Integer> e : GIVES.entrySet()) {
            if (coalMust <= 0) {
                break;
            }

            if (coal.test(e.getKey())) {
                int n = Math.min(e.getValue(), coalMust);
                e.setValue(e.getValue() - n);
                coalMust -= n;
                leftBehind += n;
            }
        }

        GIVES.values().removeIf(nx -> nx <= 0);
        return leftBehind;
    }

    public static final class Spread {
        public final EnumSet<WoodenThings.Thing> goals2 = EnumSet.noneOf(WoodenThings.Thing.class);
        public final EnumSet<WoodenThings.Thing> now2 = EnumSet.noneOf(WoodenThings.Thing.class);
        public final List<IronThings.ArmorPiece> armorPiece = new ArrayList<>();
        public final List<IronThings.ArmorPiece> armorPieceNow = new ArrayList<>();
        public final EnumSet<WoodenThings.Thing> needAll = EnumSet.noneOf(WoodenThings.Thing.class);
        public final List<IronThings.ArmorPiece> armorPieceAll = new ArrayList<>();
        public int need;
        public int ingot;
        public int raw;
        public int inFurnace;
        public int inChest;
        public int firstWait;
        public int ingotUnderHerAcc;
        public int onPrepGoals;

        public int all2() {
            return this.ingot + this.raw + this.inFurnace + this.inChest;
        }

        public int notGrip() {
            return Math.max(0, this.need - this.all2());
        }

        public boolean existsNow() {
            return !this.now2.isEmpty() || !this.armorPieceNow.isEmpty();
        }

        @Override
        public String toString() {
            return "нужно "
                + this.need
                + " ("
                + this.needAll
                + this.armorPieceAll
                + "), слитков "
                + this.ingot
                + ", сырья "
                + this.raw
                + ", в печке "
                + this.inFurnace
                + ", в сундуках "
                + this.inChest
                + "; цель "
                + this.goals2
                + this.armorPiece
                + ", сейчас "
                + this.now2
                + this.armorPieceNow;
        }
    }

    static <P> int storedIron(Iterable<P> positions, java.util.function.ToIntFunction<P> amount) {
        int count = 0;
        for (P pos : positions) count += amount.applyAsInt(pos);
        return count;
    }

    static boolean owns(BoryaEntity who, boolean furnace, boolean material) {
        return furnace || material && (who.stockIron().needIron() || who.stockIron().smelter2() != null);
    }

    public static boolean need(BoryaEntity who, IronThings.ArmorPiece piece) {
        if (!WoodenThings.ironHowWiggle()) return false;
        if (piece == IronThings.ArmorPiece.SHIELD) {
            return Gear.canShield() && !IronThings.hasShield(who);
        }
        if (!Gear.canIronArmor() || IronThings.equippedTier(who, piece) >= 2) return false;
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            if (IronThings.matches(HouseholdAccess.stack(who, i), piece)
                    && Gear.tierArmor(HouseholdAccess.stack(who, i)) >= 2) return false;
        }
        return true;
    }

    public static boolean goals2(BoryaEntity who, WoodenThings.Thing thing) {
        return WoodenThings.ironHowWiggle() && ErrandWorld.server(who)
            && who.stockIron().spread(who, HouseholdAccess.world(who)).goals2.contains(thing);
    }

    static boolean spendForArmor(BoryaEntity who, HouseholdAccess.Area area, IronThings.ArmorPiece piece) {
        if (IronThings.ingotByHim(who) < piece.iron) return false;
        if (piece.plank2 > 0) {
            WoodenThings.inPlank(who, area.world, piece.plank2);
            if (!WoodenThings.takeOut(who, WoodenThings::plank, piece.plank2)) return false;
        }
        return IronThings.takeOutIngot(who, piece.iron);
    }

    static Spread resources(BoryaEntity who, java.util.function.IntSupplier stored) {
        return budget(who, WoodenThings.ironHowWiggle() && who.home().home() != null ? stored.getAsInt() : 0);
    }
}
