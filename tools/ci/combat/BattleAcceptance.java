package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

abstract class Foe implements Task {
    static boolean runTowardYou(BoryaEntity who) { return false; }
    static boolean behindBackN(BoryaEntity who) { return false; }
    static boolean driven(BoryaEntity who) { return who.driven; }
    boolean sheltered() { return false; }
}

// Deterministic game adapter. The actual decision tree runs in the production classes.
final class Fight extends CombatTactics<Integer, Integer> {
    static boolean always;
    Integer target = 2;
    boolean blocking, dodge, clear = true, integrated;
    String action = "";
    static boolean disabled(BoryaEntity who) { return false; }
    static boolean angryNo(BoryaEntity who) { return false; }
    static boolean onPrepHimOnTheWayThere(BoryaEntity who) { return false; }
    static boolean falls(BoryaEntity who) { return false; }
    public String name() { return "fight"; }
    public int rank() { return 56; }
    public void begin(BoryaEntity who) {}
    public void end(BoryaEntity who) {}
    public boolean done(BoryaEntity who) { return ended; }
    protected long gameTime(BoryaEntity who) { return who.now; }
    protected boolean valid(BoryaEntity who, Integer m) { return false; }
    protected double distance(BoryaEntity who, Integer m) { return m; }
    protected boolean engaged(Integer m) { return false; }
    protected boolean visible(BoryaEntity who, Integer m) { return true; }
    protected Integer threat(BoryaEntity who) { return target; }
    protected Integer homeAttacker(BoryaEntity who) { return null; }
    protected Integer ownerTarget(BoryaEntity who) { return null; }
    Integer whomGen(BoryaEntity who) { return fightTarget(who); }
    boolean canFight(BoryaEntity who, Integer m) { return true; }
    void forgetsBroken() {}
    void throwName(BoryaEntity who, Integer m, boolean off) { action = "retreat"; }
    void updateThreats(BoryaEntity who, long now) {}
    void victory(BoryaEntity who) { action = "victory"; }
    boolean canContinue(BoryaEntity who, Integer m) { return !who.tired; }
    void withNew(BoryaEntity who, Integer m) { goals2 = m; }
    boolean prepareAttack(BoryaEntity who, Integer m, long now) { return true; }
    boolean grounded(BoryaEntity who) { return true; }
    double horizontal(BoryaEntity who, Integer m) { return m; }
    boolean lineOfSight(BoryaEntity who, Integer m) { return clear; }
    boolean creeper(Integer m) { return m == 3; }
    boolean handleCreeper(BoryaEntity who, Integer m, double far, long now) {
        action = "creeper";
        return true;
    }
    boolean dodges(BoryaEntity who, Integer m, long now) {
        if (dodge) action = "dodge";
        return dodge;
    }
    boolean holdAhead(BoryaEntity who, Integer m, long now) { return false; }
    boolean inCrowd(BoryaEntity who, Integer m, double far, long now) { return false; }
    boolean grazes(BoryaEntity who, Integer m, long now) { return false; }
    boolean inJump(BoryaEntity who, Integer m, long now) { return false; }
    boolean jump(BoryaEntity who, Integer m, long now) { return false; }
    void alongWillReach(BoryaEntity who, Integer m, long now) { action = "chase"; }
    void hit(BoryaEntity who, Integer m, long now, boolean falling) { action = "hit"; }
    boolean shield(BoryaEntity who, Integer m, boolean projectile, boolean crossbowOnly) { return blocking; }
    void stepBack(BoryaEntity who, Integer m) { action = "back"; }
    boolean safeShot(BoryaEntity who, Integer m, double far) { return clear; }
    void putAwayBow(BoryaEntity who, Integer m) { who.using = false; }
    void draw(BoryaEntity who) { who.using = true; action = "draw"; }
    void shot(BoryaEntity who, Integer m, long now) { action = "shoot"; }
    boolean integratedAttack(BoryaEntity who, Integer m, long now) {
        if (integrated) action = "mod";
        return integrated;
    }
}

public final class BattleAcceptance {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private static final Fight fight = new Fight();
    private static final BoryaEntity who = new BoryaEntity();

    private static void expect(String action) {
        fight.action = "";
        fight.tick(who);
        if (!fight.action.equals(action)) throw new AssertionError(action + " != " + fight.action);
    }

    public static void main(String[] args) {
        check(fight.claims(who));
        who.home = true;
        check(!fight.claims(who));
        who.home = false;
        fight.blocking = true;
        expect("");
        check(who.shield && who.stopped);
        fight.blocking = false;
        expect("hit");
        check(!who.shield);
        fight.readyIn = 8;
        fight.leaving = 1;
        expect("back");
        expect("");
        who.now = 8;
        fight.dodge = true;
        expect("dodge");
        fight.target = 3;
        expect("creeper");
        fight.dodge = false;
        fight.target = 5;
        fight.clear = false;
        expect("chase");
        fight.clear = true;
        fight.integrated = true;
        expect("mod");
        fight.integrated = false;
        expect("draw");
        who.now += 19;
        expect("");
        who.now++;
        expect("shoot");
        who.tired = true;
        check(!fight.claims(who));
        expect("retreat");
        who.driven = true;
        who.ordered = true;
        check(!fight.claims(who));
        who.ordered = false;
        check(fight.claims(who));
        fight.target = 2;
        expect("hit");
        fight.target = null;
        expect("victory");
        System.out.println("CI_BATTLE_OK");
    }
}
