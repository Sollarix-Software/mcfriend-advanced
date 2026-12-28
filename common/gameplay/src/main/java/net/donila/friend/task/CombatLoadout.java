package net.donila.friend.task;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;

/** The stack identity matters: a sword selected for an ongoing fight stays selected
 * until it leaves the hand and the bag, even if a stronger one arrives. */
public abstract class CombatLoadout<S,T,L,P> extends EquipmentRoutine {
    private final S empty;
    private S sword;
    CombatLoadout(S empty) { this.empty = empty; this.sword = empty; }

    abstract S main(BoryaEntity who);
    abstract S off(BoryaEntity who);
    abstract void hand(BoryaEntity who, boolean secondary, S stack);
    abstract S bag(BoryaEntity who, int i);
    abstract void set(BoryaEntity who, int i, S stack);
    abstract boolean vacant(S stack);
    abstract boolean stow(BoryaEntity who, S stack);
    abstract boolean bow(S stack);
    abstract boolean shield(S stack);
    abstract boolean arrow(S stack);
    abstract boolean infinite(S stack);
    abstract void consume(S stack);
    abstract int power(S stack);
    abstract int swordTier(S stack);
    abstract float attack(S stack, T target);
    abstract L[] slots();
    abstract boolean armor(L slot);
    abstract int armorTier(S stack);
    abstract L armorSlot(S stack);
    abstract S equipped(BoryaEntity who, L slot);
    abstract double defense(S stack);
    abstract void wear(BoryaEntity who, L slot, S stack, float dropChance);
    abstract boolean sameItem(S a, S b);
    abstract void toss(BoryaEntity who, S stack, P player);

    static int bladeTier(boolean wood, boolean stone, boolean ironOrGold, boolean diamond) {
        return wood ? 1 : stone ? 2 : ironOrGold ? 3 : diamond ? 4 : 5;
    }

    static int protectionTier(boolean light, boolean notMetalTier, boolean diamond) {
        return light ? 1 : !notMetalTier ? 2 : diamond ? 3 : 4;
    }

    static double armorScore(double defense, double toughness, int protection) {
        return defense / 2.0 + toughness / 2.0 + 0.5 * protection;
    }

    static float enchanted(float damage, int sharpness, int smite, int bane) {
        if (sharpness > 0) damage += 0.5F * sharpness + 0.5F;
        damage += 2.5F * smite;
        return damage + 2.5F * bane;
    }

    static double swordScore(float damage) { return 3.0 * (damage - 3.0F); }

    private S find(BoryaEntity who, Predicate<S> match, boolean includeHand) {
        if (includeHand && match.test(main(who))) return main(who);
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            S stack = bag(who, i);
            if (match.test(stack)) return stack;
        }
        return empty;
    }

    final boolean carriesBow(BoryaEntity who) { return !vacant(find(who, this::bow, true)); }
    final boolean carriesShield(BoryaEntity who) {
        return shield(off(who)) || !vacant(find(who, this::shield, false));
    }
    final boolean carriesArrows(BoryaEntity who) { return !vacant(find(who, this::arrow, false)); }

    final void shoot(BoryaEntity who, S weapon) {
        if (!infinite(weapon)) consume(find(who, this::arrow, false));
    }

    private boolean swap(BoryaEntity who, S stack, boolean secondary) {
        if (vacant(stack) || !secondary && main(who) == stack) return false;
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            if (bag(who, i) != stack) continue;
            set(who, i, secondary ? off(who) : main(who));
            hand(who, secondary, stack);
            return true;
        }
        return false;
    }

    final boolean tookOutShield(BoryaEntity who) {
        fightHim(who);
        if (shield(off(who))) return true;
        if (!swap(who, find(who, this::shield, false), true)) return false;
        shieldTakeIn = ErrandWorld.time(who);
        return true;
    }

    final S chooseBow(BoryaEntity who) {
        return strongest(main(who), empty, HouseholdAccess.size(who), i -> bag(who, i), this::bow, this::power);
    }

    final void tookOutBow(BoryaEntity who) {
        fightHim(who);
        if (swap(who, chooseBow(who), false)) bowTakeIn = ErrandWorld.time(who);
    }

    final void byTakeBow(BoryaEntity who, T target) {
        S inHand = main(who);
        if (!bow(inHand)) return;
        returnSword(who, target);
        if (main(who) == inHand && stow(who, inHand)) hand(who, false, empty);
    }

    final S chooseSword(BoryaEntity who, T target) {
        return strongest(main(who), empty, HouseholdAccess.size(who), i -> bag(who, i),
                stack -> canSword(swordTier(stack)), stack -> attack(stack, target));
    }

    private boolean retained(BoryaEntity who) {
        return !vacant(sword) && find(who, s -> s == sword, true) == sword;
    }

    final void tookOutSword(BoryaEntity who, T target) {
        fightHim(who);
        sword = chooseSword(who, target);
        swap(who, sword, false);
    }

    final void returnSword(BoryaEntity who, T target) {
        if (!retained(who)) tookOutSword(who, target);
        else {
            fightHim(who);
            swap(who, sword, false);
        }
    }

    final S swordForBrawl(BoryaEntity who, T target) {
        return who.tasks().current() instanceof Fight && retained(who) ? sword : chooseSword(who, target);
    }

    @Override final void stowWeapon(BoryaEntity who) {
        S weapon = main(who);
        if (swordTier(weapon) > 0 || bow(weapon)) {
            sword = empty;
            if (stow(who, weapon)) hand(who, false, empty);
        }
    }

    @Override final void stowShield(BoryaEntity who) {
        S stack = off(who);
        if (shield(stack) && stow(who, stack)) hand(who, true, empty);
    }

    final void giveBack(BoryaEntity who, S what, P player) {
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            S stack = bag(who, i);
            if (!sameItem(stack, what)) continue;
            set(who, i, empty);
            toss(who, stack, player);
            return;
        }
        S stack = main(who);
        if (sameItem(stack, what)) {
            hand(who, false, empty);
            toss(who, stack, player);
        }
    }

    final boolean fullNetherite(BoryaEntity who) {
        if (!canSword(5) || vacant(find(who, s -> swordTier(s) == 5, true))) return false;
        for (L slot : slots()) if (armor(slot) && armorTier(equipped(who, slot)) < 4) return false;
        return true;
    }

    final void upgrade(BoryaEntity who) {
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            S stack = bag(who, i);
            if (!canArmor(armorTier(stack))) continue;
            L slot = armorSlot(stack);
            S worn = equipped(who, slot);
            if (defense(stack) > defense(worn)) {
                set(who, i, worn);
                wear(who, slot, stack, 2.0F);
            }
        }
    }

    final boolean wearingArmor(BoryaEntity who) {
        for (L slot : slots()) if (armor(slot) && !vacant(equipped(who, slot))) return true;
        return false;
    }

    final double rating(BoryaEntity who, boolean arrows, T target) {
        S weapon = swordForBrawl(who, target);
        double value = swordTier(weapon) > 0 ? swordScore(attack(weapon, target)) : 0;
        if (canBow(who)) value += arrows ? 1.0 : 3.0;
        if (canShield(who)) value += arrows ? 8.0 : 6.0;
        for (L slot : slots()) if (armor(slot)) value += defense(equipped(who, slot));
        return value;
    }
}
