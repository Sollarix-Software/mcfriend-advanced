package net.donila.friend.entity;
import java.util.Set;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.Pickaxe;
import net.donila.friend.task.Gear;
import net.donila.friend.wood.Axes;

/**
 * Layout and ranking shared by all native containers. Slot numbers are part of
 * the saved-world format. Internal writes must bypass the external fit check.
 */
public abstract class SackRules<S> extends SackContainer {
    abstract S readSlot(int slot);
    abstract void storeSlot(int slot, S value);

    // Native setters can call setChanged/markDirty before both halves of a swap are stored.
    // Only the enclosing operation may notify listeners after the bag is consistent.
    private boolean writingSlot;
    final boolean writingSlot() { return writingSlot; }

    private void writeSlot(int slot, S value) {
        writingSlot = true;
        try {
            storeSlot(slot, value);
        } finally {
            writingSlot = false;
        }
    }

    abstract S emptyStack();
    abstract boolean empty(S value);
    abstract boolean compatible(S first, S second);
    abstract int amount(S value);
    abstract int capacity(S value);
    abstract void move(S from, S to, int amount);
    abstract S split(S value, int amount);
    abstract int kind(S value);
    abstract int score(int kind, S value);
    abstract boolean buildingBlock(S value);
    abstract boolean matchesBlock(S value, boolean dirt);
    abstract void changedBag();

    public static final int USUALLY2 = 27;
    public static final int PICKAXE = 27;
    public static final int AXE = 28;
    public static final int SHOVEL = 29;
    public static final int HOE = 30;
    public static final int SWORD = 31;
    public static final int BOW = 32;
    public static final int ARROW = 33;
    public static final int SHIELD = 34;
    public static final int BLOCK_1 = 35;
    public static final int BLOCK_2 = 36;
    public static final int STOCK_PICKAXE = 37;
    public static final int STOCK_AXE = 38;
    public static final int STOCK_SHOVEL = 39;
    public static final int STOCK_HOE = 40;
    public static final int STOCK_SWORD = 41;
    public static final int STOCK_BOW = 42;
    public static final int STOCK_SHIELD = 43;
    public static final int ALL = 44;
    public static final int[] IN_WINDOW = new int[]{27, 28, 29, 30, 31, 32, 33, 34};
    public static final int[] BLOCK = new int[]{35, 36};
    private static final int[] ONE_THING = new int[]{27, 28, 29, 30, 31, 32, 34};
    public static final int[] STOCK = new int[]{37, 38, 39, 40, 41, 42, 43};
    private static final int[] USUALLY = new int[27];

    public static int stock(int cellN) {
        for (int toward = 0; toward < ONE_THING.length; toward++) {
            if (ONE_THING[toward] == cellN) {
                return STOCK[toward];
            }
        }

        return -1;
    }

    public static int main(int place3) {
        for (int toward = 0; toward < STOCK.length; toward++) {
            if (STOCK[toward] == place3) {
                return ONE_THING[toward];
            }
        }

        return -1;
    }

    SackRules() { super(ALL); }

    static boolean accepts(int slot, int kind) {
        if (slot < USUALLY2) return true;
        if (slot == BLOCK_1 || slot == BLOCK_2) return kind == BLOCK_1;
        int primary = main(slot);
        return kind == (primary >= 0 ? primary : slot);
    }

    private boolean fits(int slot, S value) {
        return slot < USUALLY2 || empty(value) || accepts(slot, kind(value));
    }

    final void replaceInvalid(int slot, S value) {
        writeSlot(slot, emptyStack());
        S remainder = layOut(value);
        if (!empty(remainder)) writeSlot(slot, remainder);
        changedBag();
    }

    private static int[] place2(int own2) {
        if (own2 == 35) {
            return BLOCK;
        }

        int stock = stock(own2);
        return stock >= 0 ? new int[]{own2, stock} : new int[]{own2};
    }

    public static boolean availableSlot(int slot) {
        return slot >= USUALLY2 || slot < net.donila.friend.skills.BoryaSkills.bagSlots();
    }

    public boolean hasOverflow() {
        for (int slot = net.donila.friend.skills.BoryaSkills.bagSlots(); slot < USUALLY2; slot++) {
            if (!empty(readSlot(slot))) return true;
        }
        return false;
    }

    final boolean roomFor(S stack) {
        for (int i = 0; i < ALL; i++) {
            if (!availableSlot(i)) continue;
            S there2 = readSlot(i);
            if (empty(there2) ? fits(i, stack) && capacity(stack) > 0 : compatible(there2, stack) && amount(there2) < capacity(there2)) {
                return true;
            }
        }

        return false;
    }

    final S layOut(S s) {
        int whose = kind(s);
        if (whose >= 0) {
            s = this.in(place2(whose), s);
        }

        return empty(s) ? emptyStack() : this.in(USUALLY, s);
    }

    private S in(int[] place2, S s) {
        for (int i : place2) {
            if (!availableSlot(i)) continue;
            if (empty(s)) {
                return emptyStack();
            }

            S there2 = readSlot(i);
            if (!empty(there2) && compatible(there2, s)) {
                int fits = capacity(there2) - amount(there2);
                if (fits > 0) {
                    int n = Math.min(fits, amount(s));
                    move(s, there2, n);
                }
            }
        }

        for (int i : place2) {
            if (!availableSlot(i)) continue;
            if (empty(s)) {
                return emptyStack();
            }

            if (empty(readSlot(i))) {
                int max = capacity(s);
                if (max == 0) continue;
                if (amount(s) <= max) {
                    writeSlot(i, s);
                    return emptyStack();
                }

                writeSlot(i, split(s, max));
            }
        }

        return empty(s) ? emptyStack() : s;
    }

    public boolean atTake() {
        return this.atTake(java.util.Collections.emptySet());
    }

    public boolean atTake(Set<Integer> inHand) {
        boolean was = false;

        for (int i = USUALLY2; i < ALL; i++) {
            S s = readSlot(i);
            if (!empty(s) && !fits(i, s)) {
                writeSlot(i, emptyStack());
                S nowhere = this.in(USUALLY, s);
                if (!empty(nowhere)) {
                    writeSlot(i, nowhere);
                }

                was = true;
            }
        }

        for (int toward = 0; toward < ONE_THING.length; toward++) {
            int cellN = ONE_THING[toward];
            int stock = STOCK[toward];
            if (inHand.contains(cellN)) {
                S there2 = readSlot(cellN);
                if (!empty(there2)) {
                    writeSlot(cellN, emptyStack());
                    S nowhere = empty(readSlot(stock)) ? this.in(new int[]{stock}, there2) : there2;
                    if (!empty(nowhere)) {
                        nowhere = this.in(USUALLY, nowhere);
                    }

                    if (empty(nowhere)) {
                        was = true;
                    } else {
                        writeSlot(cellN, nowhere);
                    }
                }

                was |= this.bestIn(stock, cellN, USUALLY);
            } else {
                was |= this.bestIn(cellN, cellN, new int[]{stock});
                was |= this.bestIn(cellN, cellN, USUALLY);
                was |= this.bestIn(stock, cellN, USUALLY);
            }
        }

        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
            S s = readSlot(i);
            if (kind(s) == ARROW) {
                int was2 = amount(s);
                S rem = this.in(new int[]{ARROW}, s);
                writeSlot(i, rem);
                was |= amount(rem) != was2 || empty(rem);
            }
        }

        was |= this.gatherBlocks();
        if (was) {
            changedBag();
        }

        return was;
    }

    private boolean bestIn(int whereTo, int genus, int[] fromWhere) {
        int best = -1;
        int bestWeight = score(genus, readSlot(whereTo));

        for (int i : fromWhere) {
            if (!availableSlot(i)) continue;
            if (i != whereTo) {
                S s = readSlot(i);
                if (kind(s) == genus) {
                    int in = score(genus, s);
                    if (in > bestWeight) {
                        best = i;
                        bestWeight = in;
                    }
                }
            }
        }

        if (best < 0) {
            return false;
        }

        S was = readSlot(whereTo);
        writeSlot(whereTo, readSlot(best));
        writeSlot(best, was);
        return true;
    }

    public boolean completeBlock() {
        if (empty(readSlot(BLOCK_1)) && empty(readSlot(BLOCK_2))) {
            boolean movedOver = false;

            for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
                S s = readSlot(i);
                if (buildingBlock(s)) {
                    int was = amount(s);
                    S rem = this.in(BLOCK, s);
                    writeSlot(i, rem);
                    movedOver |= empty(rem) || amount(rem) != was;
                }
            }

            if (movedOver) {
                changedBag();
            }

            return movedOver;
        } else {
            return false;
        }
    }

    public boolean collectMoreBlock() {
        boolean moved = gatherBlocks();
        if (moved) changedBag();
        return moved;
    }

    private boolean gatherBlocks() {
        boolean movedOver = false;

        for (int material = 0; material < 2; material++) {
            for (int ya : BLOCK) {
                if (empty(readSlot(ya))) {
                    for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
                        S s = readSlot(i);
                        if (matchesBlock(s, material == 0)) {
                            int max = capacity(s);
                            if (max == 0) continue;
                            if (amount(s) > max) {
                                writeSlot(ya, split(s, max));
                            } else {
                                writeSlot(ya, s);
                                writeSlot(i, emptyStack());
                            }
                            movedOver = true;
                            break;
                        }
                    }
                }
            }
        }

        for (int ya : BLOCK) {
            S there2 = readSlot(ya);
            if (buildingBlock(there2)) {
                for (int i = 0; i < USUALLY2 && amount(there2) < capacity(there2); i++) {
                    S s = readSlot(i);
                    if (!empty(s) && compatible(there2, s)) {
                        int n = Math.min(capacity(there2) - amount(there2), amount(s));
                        move(s, there2, n);
                        if (empty(s)) {
                            writeSlot(i, emptyStack());
                        }

                        movedOver = true;
                    }
                }
            }
        }

        return movedOver;
    }

    public int blockInCell() {
        int n = 0;

        for (int ya : BLOCK) {
            S s = readSlot(ya);
            if (buildingBlock(s)) {
                n += amount(s);
            }
        }

        return n;
    }

    public int blockInSack() {
        int n = 0;

        for (int i = 0; i < USUALLY2; i++) {
            S s = readSlot(i);
            if (buildingBlock(s)) {
                n += amount(s);
            }
        }

        return n;
    }

    static int weight(int cellN, BoryaSack.Rated item) {
        if (item.stack.isEmpty() || BoryaSack.own2(item.stack) != cellN) {
            return 0;
        }

        if (cellN == 31) {
            int with = Gear.tierSword(item.stack);
            boolean can = with > 0 && (Gear.canOnPrepWall >= with || OpenSkills.opens("fight", "м" + with));
            return (can ? 1000 : 100) + Math.round(Gear.strengthSword(item.stack) * 10.0F);
        }

        if (cellN == 32) {
            return 100 + item.power();
        }

        if (cellN == 34) {
            return 100 + Math.max(0, item.durability()) / 1000;
        }

        int with = BoryaSack.tier(item.stack);
        if (cellN == 27) {
            if (Pickaxe.howWiggle()) {
                if (!BoryaSack.alongStrength(item.stack)) {
                    return 10 + with;
                }

                if (FormerOwnerPickaxe.she(item.stack)) {
                    return 100000;
                }
            }

            return with < 3 ? 100 + with : 1000 + item.stoneSpeed();
        } else {
            boolean can = with > 0 && with <= OpenSkills.tool();
            if (cellN == 28) {
                return (can ? 10000 : 1000) + Axes.rank(item.stack);
            } else {
                return cellN != 29 && cellN != 30 ? (can ? 100 : 10) + with : (can ? 10000 : 1000) + BoryaSack.rank(item.stack, cellN);
            }
        }
    }

    static <I> I icon(int slot, String toolPrefix, String armorPrefix,
                      java.util.function.Function<String, I> vanilla,
                      java.util.function.Function<String, I> custom) {
        int primary = main(slot);
        switch (primary < 0 ? slot : primary) {
            case PICKAXE: return vanilla.apply(toolPrefix + "pickaxe");
            case AXE: return vanilla.apply(toolPrefix + "axe");
            case SHOVEL: return vanilla.apply(toolPrefix + "shovel");
            case HOE: return vanilla.apply(toolPrefix + "hoe");
            case SWORD: return vanilla.apply(toolPrefix + "sword");
            case BOW: return custom.apply(toolPrefix + "bow");
            case ARROW: return custom.apply(toolPrefix + "arrows");
            case SHIELD: return vanilla.apply(armorPrefix + "shield");
            case BLOCK_1:
            case BLOCK_2: return custom.apply(toolPrefix + "blocks");
            default: return null;
        }
    }

    static int materialTier(boolean wood, boolean stoneOrGold, boolean iron, boolean diamond) {
        if (wood) return 1;
        if (stoneOrGold) return 2;
        if (iron) return 3;
        return diamond ? 4 : 5;
    }

    static int toolRank(boolean golden, int speed) {
        return (golden ? 1 : 500) + speed;
    }

    static boolean unsuitableShovel(BoryaSack.Rated item) {
        return item.shovel() && !usable(item);
    }

    final boolean mayPlace(int slot, S value) {
        return availableSlot(slot) && fits(slot, value);
    }

    final boolean redirected(int slot, S value) {
        if (slot < 0 || slot >= ALL || fits(slot, value)) return false;
        replaceInvalid(slot, value);
        return true;
    }

    static int speed(double base, double efficiency) {
        return (int)Math.min(499L, Math.round((base > 1.0 ? base + efficiency : base) * 10.0));
    }

    static int toolWeight(BoryaSack.Rated item) {
        if (item.shovel()) {
            int tier = BoryaSack.tier(item.stack);
            return (tier > 0 && tier <= OpenSkills.tool() ? 10000 : 1000) + BoryaSack.rank(item.stack, SHOVEL);
        }
        int slot = equipmentSlot(item);
        return slot == PICKAXE || slot == AXE || slot == HOE ? weight(slot, item) : 0;
    }

    static {
        int i = 0;

        while (i < USUALLY2) {
            USUALLY[i] = i++;
        }
    }

    static int equipmentSlot(BoryaSack.Rated item) {
        if (item.empty()) return -1;
        if (item.pickaxe()) return PICKAXE;
        if (item.axe()) return AXE;
        if (item.shovel()) return usable(item) ? SHOVEL : -1;
        if (item.hoe()) return HOE;
        if (item.sword()) return SWORD;
        if (item.bow()) return BOW;
        if (item.arrows()) return ARROW;
        if (item.shield()) return SHIELD;
        return item.blocks() ? BLOCK_1 : -1;
    }

    static boolean usable(BoryaSack.Rated item) {
        if (item.axe() || item.shovel() || item.hoe()) {
            return BoryaSack.tier(item.stack) <= OpenSkills.tool();
        }
        return !item.pickaxe() || BoryaSack.tier(item.stack) <= Pickaxe.tierPickaxe();
    }

    static boolean fits(int slot, BoryaSack.Rated item) {
        return slot < USUALLY2 || item.empty() || accepts(slot, equipmentSlot(item));
    }

    final S addCopy(S value) {
        if (empty(value)) return emptyStack();
        S rest = layOut(copyStack(value));
        changedBag();
        return rest;
    }

    abstract S copyStack(S value);
}
