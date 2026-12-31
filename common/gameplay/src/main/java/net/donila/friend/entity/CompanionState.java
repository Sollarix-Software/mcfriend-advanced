package net.donila.friend.entity;

import java.util.Collection;
import java.util.Collections;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.drop.Drops;
import net.donila.friend.face.Trick;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Meters;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.mind.Settings;
import net.donila.friend.module.emotecraft.BoryaGesture;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.note.Notes;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Met;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Said;
import net.donila.friend.task.AtEntrance;
import net.donila.friend.task.BlockStock;
import net.donila.friend.task.Building;
import net.donila.friend.task.Buildings;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Faint;
import net.donila.friend.task.Fish;
import net.donila.friend.task.Flowers;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Gear;
import net.donila.friend.task.Grove;
import net.donila.friend.task.HomeBuilding;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.HomeRepair;
import net.donila.friend.task.Hunger;
import net.donila.friend.task.Inventory;
import net.donila.friend.task.IronStock;
import net.donila.friend.task.LongRun;
import net.donila.friend.task.Mine;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.OtherWorld;
import net.donila.friend.task.OwnMine;
import net.donila.friend.task.Pickaxe;
import net.donila.friend.task.RainTalk;
import net.donila.friend.task.Separation;
import net.donila.friend.task.Shelter;
import net.donila.friend.task.Task;
import net.donila.friend.task.Tasks;
import net.donila.friend.task.Throws;
import net.donila.friend.task.TiredTalk;
import net.donila.friend.task.Underground;
import net.donila.friend.task.Valuables;
import net.donila.friend.task.Watched;
import net.donila.friend.task.Water;
import net.donila.friend.task.WoodStock;
import net.donila.friend.wood.Request;
import net.donila.friend.entity.BoryaEntity.SeeOff;
import net.donila.friend.entity.BoryaEntity.PickedUp;

/** Shared companion rules, timers and task state. The concrete entity supplies Minecraft operations. */
public abstract class CompanionState extends WalkerEntity {
    CompanionState(WalkerEntity.Spawn spawn) {
        super(spawn.type, spawn.world);
    }

    int crampedTo;
    int inspectsTo;
    final CompanionLooks looks = new CompanionLooks();
    private long earsUntil;
    private int previewExpression = -1;

    public final void previewEars(int ears, int expression) {
        BoryaEntity who = companion();
        if (!who.clientWorld()) return;
        who.earStyle(ears);
        previewExpression = expression;
    }

    public final boolean previewingEars() { return previewExpression >= 0; }

    public final int earExpression() {
        if (previewExpression >= 0) return previewExpression;
        BoryaEntity who = companion();
        return EarStyle.expression(who.earPose(), who.isSleeping(), who.inspects(),
            earsForFace(Math.abs(who.eyes().face().trick())),
            who.bubble().text().isEmpty() ? "" : who.bubble().mood());
    }

    private static int earsForFace(int trick) {
        switch (trick) {
            case Trick.GLAD: return EarStyle.JOY;
            case Trick.GRIEF: case Trick.HURT: return EarStyle.SAD;
            case Trick.HIT: case Trick.FEAR_N: return EarStyle.FEAR;
            case Trick.ANGRY: case Trick.UNHAPPY: return EarStyle.ANGRY;
            case Trick.QUESTION: case Trick.SURPRISE: return EarStyle.INTEREST;
            case Trick.LOWER_IT: case Trick.NOT_FRIGHT: return EarStyle.SHY;
            case Trick.ALERT: case Trick.HUNT: case Trick.STRENGTH_PINCH: return EarStyle.ALERT;
            default: return EarStyle.IDLE;
        }
    }

    public final void earReaction(int reaction, int ticks) {
        BoryaEntity who = companion();
        // Sleep reactions also animate the paws and tail when ears are hidden or still.
        if (who.clientWorld() || (!who.isSleeping() && !EarStyle.moving(who.earStyle()))) return;
        who.earPose(reaction);
        earsUntil = who.behaviorTime() + ticks;
    }

    /** Read the existing listener without consuming an event or scanning for mobs. */
    final void listenWithEars() {
        BoryaEntity who = companion();
        long now = who.behaviorTime();
        if (now < earsUntil) return;
        if (who.earPose() != EarStyle.IDLE) who.earPose(EarStyle.IDLE);
        if (who.isSleeping() || EarStyle.shape(who.earStyle()) == EarStyle.NONE
            || !EarStyle.moving(who.earStyle()) || (now & 3) != 0) return;
        net.donila.friend.perception.Ears.Sound sound = who.ears().found(now,
            event -> event.who2() != who && now - event.whenName() < 4);
        if (sound != null) {
            earReaction(EarStyle.toward(sound.where().x - who.getX(), sound.where().z - who.getZ(), who.earYaw()), 16);
        } else if (now % 80 == 0 && who.weather().outsideRain() && !who.weather().inSheltered()) {
            earReaction(EarStyle.RAIN, 10);
        }
    }

    final CompanionMeetings meetings = new CompanionMeetings();
    final CompanionLife life = new CompanionLife();
    BoryaGesture gesture;
    int gestureStartedAt;
    int gestureUntil;
    final MusicReaction music = new MusicReaction();
    final Said said = new Said();
    final Met met = new Met();
    long orderedWhen;
    boolean crouch;
    static final double SHIFT = 0.5;
    boolean sneaks;
    int ticketRadius;
    boolean inShieldNow;
    static final double DUST_OFF_FROM = 0.1;
    long shieldCannotTo;
    String shieldWhere;
    long releaseIn = -4611686018427387904L;
    long blastIn = -1000L;
    public static final float POTIONS_WEAKER = 2.5f;
    long painIn = -4611686018427387904L;
    boolean burns;
    public static final int NOT_TO_TALK = 60;
    final Meters meters = Meters.forBorya(Settings.get().satietyPerMinute(), Settings.get().attentionPerMinute(), Settings.get().energyPerMinute());
    final Tiredness tired = new Tiredness();
    final TiredTalk aboutTired = new TiredTalk();
    boolean faintSaved;
    boolean burrowStands;
    long wokeHimIn = -1L;
    boolean wokeHimToMorning;
    boolean wokeHimWithoutStrength;
    final Object grumbling = new Object();
    static final double GRUMBLING_FAR = 16.0;
    int hitInSleep2;
    long hitInSleepWith = -1L;
    long hurtTo = -1L;
    public static final long HIT_WINDOW = 2400L;
    final net.donila.friend.module.PlayerHits playerHits = new net.donila.friend.module.PlayerHits();
    private final PlayerRelations relations = new PlayerRelations();

    long nextHitRemark;
    UUID poutsOnPrep;
    long poutsTo = -1L;
    long hurtBehindWallTo = -1L;
    long hurtBehindMinesTo = -1L;
    long hurtBehindWaterTo = -1L;
    long hurtBehindFurnaceTo = -1L;
    UUID pushedWho;
    long pushedIn = -4611686018427387904L;
    long changeDueIn = -1L;
    static final double CHANGE_DUE_TOOK_OUT = 3.5;
    static final int CHANGE_DUE_GETTING_UP = 6;
    static final int CHANGE_DUE_WAIT = 160;
    static final double CHANGE_DUE_CAUGHT_UP = 16.0;
    static final int CHANGE_DUE_CAUGHT_UP_TICK = 200;
    long changeDueCaughtUpWith = -1L;
    long youWillComeTo = -1L;
    public static final double YOU_WILL_COME_NEAREST = 5.0;
    static final long NOT_CAUGHT_UP_REMEMBERS = 2400L;
    Object lookWhose;
    long lookWaitTo;
    boolean lookBegan;
    Object answer = new Object();
    long answerWith = -1L;
    long answerArrived = -1L;
    long answerIn = -1L;
    static final int ANSWER_WAIT = 200;
    static final int LOOK_ANSWER = 20;
    static final int LOOK_NOT_LONG = 40;
    static final double JUMP_WITHOUT_FLIGHT = 16.0;
    Lines.Phrase youDatPhrase;
    long youDatWith = -1L;
    long youDatArrived = -1L;
    static final double YOU_DAT_NEARBY = 12.0;
    static final int AFTER_BRAWL_LOOK = 30;
    static final int AFTER_BRAWL_NOT_LONG = 60;
    long afterBrawlWith;
    long afterBrawlArrived = -1L;
    boolean afterBrawlSay;
    boolean blewPastSay;
    final Throws throwName2 = new Throws();
    static final float CHANGE_DUE_DAMAGE = 1.0f;
    UUID walledWho;
    static final float VEIN_PULSE = 0.4f;
    static final float VEIN_GOES_OUT = 0.2f;
    static final int VEIN_ANGRY = 100;
    int veinKnow = -1;
    long veinWith;
    float veinHold;
    static final double LYING_LENGTH = 2.0;
    static final double LYING_ASIDE = 0.35;
    static final double LYING_EARS = 0.1;
    boolean inBed;
    long angryRefusalTo = -1L;
    long sufferedIn = -4611686018427387904L;
    static final int HEALS_AFTER = 200;
    static final int HEALS_EVERY = 80;
    SeeOff conduct = SeeOff.NO;
    String answerConduct = "";
    boolean refusalConduct;
    final Gear gear = new Gear();
    final Underground underGround = new Underground();
    final Pickaxe pickaxe = new Pickaxe();
    final Buildings building22 = new Buildings();
    final OtherWorld otherWorld = new OtherWorld();
    boolean fromWritten;
    final Inventory inventory = new Inventory();
    final BlockStock stockBlock = new BlockStock();
    final WoodStock stockTree = new WoodStock();
    final IronStock stockIron = new IronStock();
    final Grove grove = new Grove();
    boolean fightHim;
    boolean throwName;
    int levelNShowTo;
    final Notes notes = new Notes();
    public static final String GAVE = "игрок дал";
    public static final String WILL_SAY = "сказал игроку";
    public static final String WILL_SAY_BEAST_PLAYER = "сказал зверю игрока";
    public static final String WILL_SAY_BEAST = "сказал зверю";
    public static final String WILL_SAY_ABOUT_IT_SKY = "сказал про небо";
    public static final String THROW_TALK = "бросил разговор";
    public static final String WILL_SAY_ABOUT_IT_THUNDER = "сказал про грохот";
    public static final String FLINCH = "вздрогнул";
    public static final String FAINT = "обморок";
    public static final String PERISHED = "без сознания";
    public static final String TNT_PLAYER = "игрок поджёг динамит";
    final Enemies enemy = new Enemies();
    final Watched watched = new Watched();
    final HomeMemory home = new HomeMemory();
    final BoryaBed bed = new BoryaBed();
    final HomeEvents eventHome = new HomeEvents();
    final Water water = new Water();
    final Weather weather = new Weather();
    final Mine mine = new Mine();
    final Separation parting = new Separation();
    final LongRun longRun = new LongRun();
    final Flowers flowers = new Flowers();
    final Valuables valuable = new Valuables();
    final Hunger hunger = new Hunger();
    final Fish fish = new Fish();
    final OwnMine ownMine = new OwnMine();
    UUID youWasWho;
    boolean behindMeFar;
    public static final double FAR_OFF_FROM_HOME = 100.0;
    public static final double HOME_NEARBY = 32.0;
    final Shelter sheltered2 = new Shelter();
    final RainTalk aboutRain = new RainTalk();
    final Diary diary = new Diary();
    static final int GATHER_EVERY = 10;
    int sinceGathered;
    Request firewood;
    UUID foundFood;
    long foundFoodWith;
    boolean foundFoodBehindMe;
    boolean foundFoodCalledOver;
    boolean byHome;
    boolean homeAlongButton;
    boolean homeParted;
    boolean greet;
    boolean homeSteppedTo;
    long helpNotMust;
    boolean wasOccupied;
    public static final double LISTEN2 = 24.0;
    static final double SHORT_FAR = 64.0;
    static final double SHORT_OFF_FROM_HOME = 32.0;
    String firewoodRefusal;
    public static final String REFUSAL_RAIN = "дождь";
    public static final String REFUSAL_TIRED = "устал";
    String foodRefusal;
    static final double HOME_RETURN_NEAREST = 20.0;
    boolean wasNearby;
    boolean onFootAfterDeaths;
    int yourDeaths;
    PickedUp pickedUp;
    static final int REMEMBERS_PICKS_UP = 32;
    static final int EVERY = 5;
    int sinceShown;
    public static final String BEHIND_ME = "ходить за мной";
    public static final String FROM_CHEST = "брать из моих сундуков";
    public static final String LLM = "говорить через ЛЛМ";
    long behindMeWith;
    final HomeBuilding homeBuilding = new HomeBuilding();
    final HomeRepair homeRepair = new HomeRepair();
    boolean ordered;
    int trip;
    UUID guidedPlayer;
    boolean guideStart;
    static final int MAX_CRUMBS = 120;
    boolean hurry;
    boolean caughtUp;
    boolean runsAway;
    boolean runOffFromAngry;
    long aimedWhen;
    long brokeWhen;
    int standsOnPrepSoundTo;
    static final double ANGRY_FAR = 48.0;
    boolean swimming;
    boolean building3;
    boolean buildingIfNo;
    boolean digBehindBlock;
    long swimmingTo;
    boolean digging;
    boolean withoutShovel;
    boolean underOneself;
    boolean underGroundDig;
    boolean onFoot;
    static final double UNDER_GROUND_TOWARD_YOU_DAT = 8.0;
    long upWaitWith;
    static final long UP_WAIT = 600L;
    int circleWithoutSense;
    long circleNearestTick;
    static final int SPACE = 64;
    float headBeforeBoatPosition;
    long nextPotionRemark;
    long nextOverflowRemark;
    long requestWordBedTo;
    long requestWordBeastTo;

    private BoryaEntity companion() { return (BoryaEntity)this; }

    public PlayerRelations relations() { return relations; }

    public boolean keepsDistance(UUID player) {
        return relations.avoids(player) || CompanionInteraction.refuses(companion(), player);
    }

    public boolean isFriend(UUID player) {
        return relations.friend(player) && !CompanionInteraction.refuses(companion(), player);
    }

    public boolean named() {
        return looks.named() || hasCustomName();
    }

    boolean freeForMeeting() {
        return this.isAlive() && !companion().perished() && !this.isSleeping() && !this.inFaint()
            && !this.ridingVehicle() && !this.inWater() && this.shortFall()
            && !this.ordered && !CompanionBehavior.dangerous(companion()) && !this.justHurt()
            && this.getTarget() == null && !this.hasBagOverflow() && this.withoutDoes();
    }

    public void cancelMeeting() {
        this.meetings.cancel();
    }

    public boolean tracksPlayer(UUID player) {
        UUID resident = this.home().home() == null ? null : this.home().home().whose();
        return player.equals(companion().ownerId().orElse(youWasWho != null ? youWasWho : resident));
    }

    public boolean guidingHome() {
        return this.guidedPlayer != null;
    }

    public UUID guidedHomePlayer() {
        return this.guidedPlayer;
    }

    public boolean firstTimeGuidingHome() {
        if (this.guideStart) {
            this.guideStart = false;
            return true;
        }
        return false;
    }

    public void cancelGuideHome() {
        this.guidedPlayer = null;
        this.guideStart = false;
    }

    public Said said() {
        return this.said;
    }

    public Met met() {
        return this.met;
    }

    public void sneaks(boolean must) {
        this.sneaks = must;
    }

    static final double SHIELD_SPEED_PENALTY = -0.8;
    abstract boolean offHandShield();
    abstract void startOffHand();
    abstract void stopShieldUse();

    public final void liftsShield() {
        BoryaEntity who = companion();
        if (who.shieldLifts() || !offHandShield() || !shieldMay() || gear.shieldOnlyTake(who)) return;
        if (who.isUsingItem()) stopShieldUse();
        startOffHand();
    }

    public final void lowerItShield() {
        if (companion().shieldLifts()) stopShieldUse();
    }

    final void disableShieldUntilReady() {
        shieldCannotTo = motionTime() + 100L;
        stopShieldUse();
    }

    // Vanilla doHurtEquipment, for versions that only implement armor wear on players.
    static int armorWear(float amount) {
        return amount > 0.0F ? (int)Math.max(1.0F, amount / 4.0F) : 0;
    }

    static int shieldWear(float amount) {
        return amount < 3.0F ? 0 : 1 + (int)Math.floor(amount);
    }

    public boolean shieldMay() {
        return this.motionTime() >= this.shieldCannotTo;
    }

    public String shieldWhere() {
        return this.shieldWhere;
    }

    public boolean arrowHitIt(UUID arrow) {
        return companion().arrowInHim.contains(arrow);
    }

    public long blastIn() {
        return this.blastIn;
    }

    public boolean notToTalk() {
        return this.isOnFire() || this.motionTime() - this.painIn < 60L;
    }

    void caughtFire() {
        boolean willSay = !this.isSleeping() && !this.inFaint() && Remark.say2(companion(), Lines.BURNS, null);
        McFriend.LOGGER.info("Боря: загорелся — {}", (willSay ? "фраза про огонь" : "молча"));
    }

    public Meters meters() {
        return this.meters;
    }

    public Tiredness tired() {
        return this.tired;
    }

    public TiredTalk aboutTired() {
        return this.aboutTired;
    }

    public boolean inFaint() {
        return companion().tasks.current() instanceof Faint;
    }

    public boolean faintSaved() {
        return this.faintSaved;
    }

    public void faintSaved(boolean was) {
        this.faintSaved = was;
    }

    public boolean burrowStands() {
        return this.burrowStands;
    }

    public void burrowStands(boolean stands) {
        this.burrowStands = stands;
    }

    public long wokeHimIn() {
        return this.wokeHimIn;
    }

    public boolean wokeHimToMorning() {
        return this.wokeHimToMorning;
    }

    public boolean wokeHimWithoutStrength() {
        return this.wokeHimWithoutStrength;
    }

    public void wokeHim(long whenName, boolean toMorning, boolean withoutStrength) {
        this.wokeHimIn = whenName;
        this.wokeHimToMorning = toMorning;
        this.wokeHimWithoutStrength = withoutStrength;
    }

    public void wokeHimForgets() {
        this.wokeHimIn = -1L;
        this.wokeHimToMorning = false;
        this.wokeHimWithoutStrength = false;
    }

    public int hitInSleep(long now2) {
        if (this.hitInSleepWith < 0L || now2 - this.hitInSleepWith > 2400L) {
            this.hitInSleep2 = 0;
            this.hitInSleepWith = now2;
        }
        return ++this.hitInSleep2;
    }

    public void hitInSleepForgets() {
        this.hitInSleep2 = 0;
        this.hitInSleepWith = -1L;
    }

    public long hurtTo() {
        return this.hurtTo;
    }

    public void hurtTo(long whenName) {
        this.hurtTo = whenName;
    }

    public void hurtBehindWall(long whenName) {
        this.hurtTo = whenName;
        this.hurtBehindWallTo = whenName;
    }

    public boolean angryBehindWall() {
        return this.angry() && this.hurtTo == this.hurtBehindWallTo;
    }

    public void hurtBehindMines(long whenName) {
        this.hurtTo = whenName;
        this.hurtBehindMinesTo = whenName;
    }

    public boolean angryBehindMines() {
        return this.angry() && this.hurtTo == this.hurtBehindMinesTo;
    }

    public void hurtBehindWater(long whenName) {
        this.hurtTo = whenName;
        this.hurtBehindWaterTo = whenName;
    }

    public boolean angryBehindWater() {
        return this.angry() && this.hurtTo == this.hurtBehindWaterTo;
    }

    public void hurtBehindFurnace(long whenName) {
        this.hurtTo = whenName;
        this.hurtBehindFurnaceTo = whenName;
    }

    public boolean angryBehindFurnace() {
        return this.angry() && this.hurtTo == this.hurtBehindFurnaceTo;
    }

    public boolean answer3() {
        return companion().answer4 != null || this.youDatPhrase != null && !CompanionBehavior.dangerous(companion());
    }

    boolean withoutDoes() {
        Task task2 = companion().tasks.current();
        return task2 == null || task2 instanceof NothingToDo || task2 instanceof HomeIdle || task2 instanceof AtEntrance || companion().tasks.standsBehindByYou(companion());
    }

    public boolean phraseYouDat() {
        Object whose = companion().bubble.whose();
        if (whose == null) {
            return false;
        }
        if (whose == this.answer || whose == this.grumbling) {
            return true;
        }
        Lines.Phrase f = companion().bubble.phraseNow();
        return f != null && f.youDat();
    }

    public void blewPast() {
        this.blewPastSay = true;
    }

    boolean ownGaze(Object whose) {
        return whose != null && (whose == this.answer || whose == this.grumbling || whose == this.lookWhose);
    }

    public boolean guardsMay() {
        return !(this.isSleeping() || this.inFaint() || CompanionBehavior.dangerous(companion()) || this.youDatPhrase != null || companion().answer4 != null && this.answerWith >= 0L || this.lookWhose != null && companion().bubble.whose() == this.lookWhose);
    }

    public String whySoNotGuards() {
        if (this.isSleeping()) {
            return "спит";
        }
        if (this.inFaint()) {
            return "в обмороке";
        }
        if (CompanionBehavior.dangerous(companion())) {
            return this.runsAway ? "удирает" : "опасно";
        }
        if (this.youDatPhrase != null) {
            return "фраза тебе";
        }
        if (companion().answer4 != null && this.answerWith >= 0L) {
            return "отвечает тебе";
        }
        return this.lookWhose != null && companion().bubble.whose() == this.lookWhose ? "смотрит, пока говорит" : "";
    }

    public Throws throwName2() {
        return this.throwName2;
    }

    public boolean changeDueWait() {
        return companion().changeDueWhomDat != null;
    }

    public boolean changeDueCaughtUp() {
        return companion().changeDueWhomDat != null && this.changeDueCaughtUpWith >= 0L;
    }

    public boolean angry() {
        return this.motionTime() < this.hurtTo;
    }

    public UUID walledWho() {
        return this.walledWho;
    }

    public boolean angrySilent(Object whose) {
        return this.angry() && whose != this.grumbling;
    }

    public float veinScale() {
        int number = companion().veinNumber();
        if (this.veinKnow < 0) {
            this.veinKnow = number;
            return 0.0f;
        }
        if (number != this.veinKnow) {
            this.veinKnow = number;
            this.veinWith = System.nanoTime();
            this.veinHold = companion().veinDuration();
        }
        if (this.veinWith == 0L) {
            return 0.0f;
        }
        double pastTense = (double)(System.nanoTime() - this.veinWith) / 1.0E9;
        if (pastTense >= (double)(this.veinHold + 0.2f)) {
            return 0.0f;
        }
        float scale = 1.0f;
        if (pastTense < (double)1.2f) {
            double share2 = pastTense % (double)0.4f / (double)0.4f;
            scale += 0.25f * (float)Math.sin(share2 * Math.PI);
        }
        if (pastTense > (double)this.veinHold) {
            scale *= (float)(1.0 - (pastTense - (double)this.veinHold) / (double)0.2f);
        }
        return scale;
    }

    public Object grumbling() {
        return this.grumbling;
    }

    public boolean angryRefusal() {
        return this.motionTime() < this.angryRefusalTo;
    }

    public void angryRefusal(long to) {
        this.angryRefusalTo = to;
    }

    protected boolean withoutConsciousness() {
        return Faint.lying(companion()) || companion().perished() || Foe.lying(companion());
    }

    public SeeOff conduct() {
        return this.conduct;
    }

    public void conduct(SeeOff how) {
        this.conduct = how;
        this.answerConduct = "";
    }

    public String answerConduct() {
        return this.answerConduct;
    }

    public void answerConduct(String answer) {
        this.answerConduct = answer;
    }

    public boolean refusalConduct() {
        return this.refusalConduct;
    }

    public void refusalConduct(boolean was) {
        this.refusalConduct = was;
    }

    public Gear gear() {
        return this.gear;
    }

    public Underground underGround() {
        return this.underGround;
    }

    public Pickaxe pickaxe() {
        return companion().pickaxe;
    }

    public Buildings building22() {
        return this.building22;
    }

    public OtherWorld otherWorld() {
        return this.otherWorld;
    }

    protected boolean quietGo() {
        return this.building22.darkness();
    }

    public Inventory inventory() {
        return this.inventory;
    }

    public BlockStock stockBlock() {
        return this.stockBlock;
    }

    public WoodStock stockTree() {
        return this.stockTree;
    }

    public IronStock stockIron() {
        return this.stockIron;
    }

    public Grove grove() {
        return this.grove;
    }

    public boolean fightHimNow() {
        return this.fightHim;
    }

    public void fightHim(boolean yes) {
        this.fightHim = yes;
    }

    public boolean throwName() {
        return this.throwName;
    }

    public void throwName(boolean was) {
        this.throwName = was;
    }

    public void showLevelN() {
        this.levelNShowTo = this.walkAge() + 60;
    }

    public boolean wounded() {
        return this.getHealth() < this.getMaxHealth() / 2.0f;
    }

    void heals() {
        if (companion().perished() || !this.isAlive() || this.isSleeping() || this.inFaint() || this.getHealth() >= this.getMaxHealth() || this.meters.value("сытость") < 5.0) {
            return;
        }
        if (this.motionTime() - this.sufferedIn >= 200L && this.walkAge() % 80 == 0) {
            this.heal(1.0f);
        }
    }

    public Notes notes() {
        return this.notes;
    }

    public Enemies enemy() {
        return this.enemy;
    }

    public Watched watched() {
        return this.watched;
    }

    public HomeMemory home() {
        return this.home;
    }

    public HomeRepair homeRepair() {
        return this.homeRepair;
    }

    public BoryaBed bed() {
        return this.bed;
    }

    public HomeEvents eventHome() {
        return this.eventHome;
    }

    public Water water() {
        return this.water;
    }

    public Separation parting() {
        return this.parting;
    }

    public LongRun longRun() {
        return this.longRun;
    }

    public Valuables valuable() {
        return this.valuable;
    }

    public Hunger hunger() {
        return this.hunger;
    }

    public Flowers flowers() {
        return this.flowers;
    }

    public Fish fish() {
        return this.fish;
    }

    public Mine mine() {
        return this.mine;
    }

    public OwnMine ownMine() {
        return this.ownMine;
    }

    public boolean behindMeFar() {
        return this.behindMeFar;
    }

    public void behindMeFarAtOnceNow() {
        TravelState.behindMeFarCheck(companion());
    }

    public boolean youStopped() {
        return TravelState.youStopped(companion());
    }

    public Weather weather() {
        return this.weather;
    }

    public Shelter sheltered2() {
        return this.sheltered2;
    }

    public RainTalk aboutRain() {
        return this.aboutRain;
    }

    public Diary diary() {
        return this.diary;
    }

    public boolean hasBagOverflow() {
        return ((BoryaSack) this.bag()).hasOverflow();
    }

    void take(Drops.Taken taken) {
        long whenName = this.motionTime();
        if (taken.gift()) companion().noteGift(taken.what(), taken.from());
        this.pickedUp = new PickedUp(taken.what().copy(), taken.from(), whenName, whenName - (long)taken.age());
        companion().picksUp.addLast(this.pickedUp);
        if (companion().picksUp.size() > 32) {
            companion().picksUp.removeFirst();
        }
        this.flowers.pickedUp(companion(), taken);
        this.underGround.pickedUp(companion(), taken);
        this.fish.pickedUp(companion(), taken);
        this.gear.tool().pickedUp(companion(), taken);
        this.valuable.pickedUp(companion(), taken);
    }

    public void notWanted(String why) {
        companion().wants.remove(why);
    }

    public UUID foundFood() {
        return this.foundFood;
    }

    public long foundFoodWith() {
        return this.foundFoodWith;
    }

    public boolean foundFoodBehindMe() {
        return this.foundFoodBehindMe;
    }

    public void foundFood(UUID whomDat, long with, boolean behindMe) {
        this.foundFood = whomDat;
        this.foundFoodWith = with;
        this.foundFoodBehindMe = behindMe;
        this.foundFoodCalledOver = false;
    }

    public boolean foundFoodCalledOver() {
        return this.foundFoodCalledOver;
    }

    public void foundFoodCalledOver2() {
        this.foundFoodCalledOver = true;
        this.foundFoodBehindMe = true;
    }

    public Request firewood() {
        return this.firewood;
    }

    public void firewood(Request requestWord) {
        this.firewood = requestWord;
    }

    public long helpNotMust() {
        return this.helpNotMust;
    }

    public void helpNotMust(long series2) {
        this.helpNotMust = series2;
    }

    public void askedBed(int tick2) {
        this.requestWordBedTo = this.motionTime() + (long)tick2;
    }

    public boolean askedBed2() {
        return this.motionTime() < this.requestWordBedTo;
    }

    public void resetRequestWordBed() {
        this.requestWordBedTo = 0L;
    }

    public void askedBeast(int tick2) {
        this.requestWordBeastTo = this.motionTime() + (long)tick2;
    }

    public boolean askedBeast2() {
        return this.motionTime() < this.requestWordBeastTo;
    }

    public void resetRequestWordBeast() {
        this.requestWordBeastTo = 0L;
    }

    public boolean byHome() {
        return this.byHome;
    }

    public boolean homeAlongButton() {
        return this.homeAlongButton;
    }

    public void home2() {
        this.homeAlongButton = true;
        this.homeParted = false;
        this.homeSteppedTo = false;
        this.byHome = true;
        McFriend.LOGGER.info("Боря: «Иди домой» — иду домой сам");
    }

    public boolean silentWithoutYouDat() {
        return this.byHome && companion().nearbyOwner(24.0) == null;
    }

    public boolean inPathHome() {
        HomeMemory.Home d3 = this.home.home();
        return this.byHome && d3 != null && (!this.homeSteppedTo || Math.hypot(this.getX() - d3.x(), this.getZ() - d3.z()) > 32.0);
    }

    public void homeSteppedTo(boolean yes) {
        this.homeSteppedTo = yes;
    }

    public boolean greet() {
        return this.greet;
    }

    public void greet(boolean yes) {
        this.greet = yes;
    }

    public void freed() {
        CompanionBehavior.byHomeCheck(companion());
    }

    public String firewoodRefusal() {
        return this.firewoodRefusal;
    }

    public void firewoodRefusal(String whySo) {
        this.firewoodRefusal = whySo;
    }

    public String foodRefusal() {
        return this.foodRefusal;
    }

    public void foodRefusal(String whySo) {
        this.foodRefusal = whySo;
    }

    public boolean wasNearby() {
        return this.wasNearby;
    }

    public void onFootTowardYou() {
        this.onFootAfterDeaths = true;
        this.wasNearby = false;
        if (!this.clientWorld()) {
            OwnLoading.hold(companion());
        }
    }

    public boolean onFootAfterDeaths() {
        return this.onFootAfterDeaths || this.otherWorld.homeOnFoot();
    }

    public PickedUp pickedUp() {
        return this.pickedUp;
    }

    public Collection<PickedUp> picksUp() {
        return Collections.unmodifiableCollection(companion().picksUp);
    }

    public boolean startGesture(BoryaGesture gesture) {
        if (this.clientWorld() || this.walkAge() < this.gestureUntil) return false;
        this.gestureUntil = this.walkAge() + gesture.duration();
        this.sendGesture(gesture.event());
        return true;
    }

    public BoryaGesture currentGesture() {
        return this.walkAge() < this.gestureUntil ? this.gesture : null;
    }

    public int gestureStartedAt() {
        return this.gestureStartedAt;
    }

    public boolean switched(String name) {
        if ("ходить за мной".equals(name) && this.ownMine.awaitingPickaxe()) return false;
        return Boolean.TRUE.equals(companion().switches.get(name));
    }

    public void flip(String name, boolean on) {
        cancelMeeting();
        if (!on && "ходить за мной".equals(name)) this.otherWorld.clearFollowTarget();
        if (companion().switches.containsKey(name)) {
            companion().switches.put(name, on);
        }
        if (BEHIND_ME.equals(name)) {
            companion().behindMePlace = null;
        }
    }

    public long behindMeWith() {
        return this.behindMeWith;
    }

    public boolean ordered() {
        return this.ordered;
    }

    public int trip() {
        return this.trip;
    }

    public Tasks tasks() {
        return companion().tasks;
    }

    public boolean hurrying() {
        return this.hurry;
    }

    public void hurry(boolean hurry) {
        this.hurry = hurry;
    }

    protected boolean runsNow() {
        if (Tiredness.step(companion()) && !this.runsAway) {
            return false;
        }
        if (this.ordered) {
            return super.runsNow();
        }
        if (this.runsAway || this.caughtUp) {
            return true;
        }
        return this.hurry && super.runsNow();
    }

    public void caughtUp(boolean must) {
        this.caughtUp = must;
    }

    public boolean runsAwayNow() {
        return this.runsAway;
    }

    public void runsAway(boolean must) {
        this.runsAway = must;
    }

    public boolean runOffFromAngry() {
        return this.runOffFromAngry;
    }

    public void runOffFromAngry(boolean must) {
        if (must && !this.runOffFromAngry) {
            companion().eyes().onPrepRun();
        }
        this.runOffFromAngry = must;
    }

    protected boolean mayRunInstead() {
        if (Tiredness.step(companion()) && !this.runsAway) {
            return false;
        }
        return this.ordered || this.hurry;
    }

    public void stop() {
        super.stop();
        this.ordered = false;
        this.digging = false;
        this.underOneself = false;
        this.underGroundDig = false;
        this.upWaitWith = -1L;
        ++this.trip;
    }

    protected void fled() {
        ++this.trip;
        this.crouch = false;
    }

    public long aimedWhen() {
        return this.aimedWhen;
    }

    public long brokeWhen() {
        return this.brokeWhen;
    }

    protected boolean standAWhile(Move move) {
        return super.standAWhile(move) || this.water.standAWhile(companion(), move) || CompanionBehavior.standsLook(companion()) || this.standsOnPrepSound();
    }

    public void standsOnPrepSound2(int tick2) {
        this.standsOnPrepSoundTo = this.walkAge() + tick2;
    }

    boolean standsOnPrepSound() {
        return this.walkAge() < this.standsOnPrepSoundTo && this.grounded() && !this.inWater() && !this.climbing();
    }

    protected boolean hasWaterDoor() {
        return true;
    }

    protected boolean detourAngry() {
        return companion().tasks.current() instanceof HomeIdle;
    }

    public Moves.Body body() {
        Moves.Digging dig2;
        Moves.Body body = super.body();
        body = body.digging(body.digging().withShaft());
        if (this.underOneself) {
            Moves.Digging dig22;
            dig22 = this.ordered ? body.digging() : body.digging().only(Moves.Only.NATURE).own(companion().building2.block2());
            if (this.digBehindBlock && !this.ordered) {
                dig22 = dig22.foreign(companion().yourNearby());
            }
            Moves.Body last2 = body.digging(dig22.lastResort()).laying(Moves.Laying.NO);
            return this.ordered || this.swimming ? last2 : last2.afraidOfWater();
        }
        if (this.ordered) {
            return body;
        }
        Moves.Laying spreads = this.building3 || this.underGroundDig ? body.laying().cautious() : Moves.Laying.NO;
        boolean inMine = companion().inMineDig();
        dig2 = this.underGroundDig || inMine ? body.digging().only(companion().existsPickaxe() ? Moves.Only.ANY : Moves.Only.SOFT).own(companion().building2.block2()).foreign(companion().yourNearby()) : body.digging().only(Moves.Only.NATURE).own(companion().building2.block2());
        if (this.digBehindBlock) {
            dig2 = dig2.foreign(companion().yourNearby());
        }
        Moves.Body self = body.digging(this.digging || inMine || this.getsOutOutward() ? dig2 : dig2.underfootOnly()).laying(spreads);
        Moves.Body result = this.swimming ? self : self.afraidOfWater();
        return result.danger(companion().angryNearby());
    }

    public void swimming(boolean may) {
        this.swimming = may;
    }

    public void building3(boolean may) {
        this.building3 = may;
    }

    public void buildingIfNo(boolean may) {
        this.buildingIfNo = may;
    }

    public void digBehindBlock(boolean may) {
        this.digBehindBlock = may;
    }

    protected boolean spreadAtAll() {
        return !this.ordered || super.spreadAtAll();
    }

    public Building building2() {
        return companion().building2;
    }

    public void swimmingTo(long to) {
        this.swimmingTo = to;
    }

    protected boolean swimAlongDoes() {
        return this.motionTime() < this.swimmingTo;
    }

    public void withoutShovel(boolean cannot) {
        this.withoutShovel = cannot;
    }

    public boolean underGroundDig() {
        return this.underGroundDig;
    }

    public void onFoot(boolean only) {
        this.onFoot = only;
    }

    protected boolean mustReach() {
        return this.underOneself;
    }

    protected boolean afterLast() {
        return TravelState.afterLast(companion());
    }

    protected boolean tryHarder(String why) {
        return CompanionBehavior.tryHarder(companion(), why);
    }
}
