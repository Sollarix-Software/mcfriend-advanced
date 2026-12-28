package net.donila.friend.task;
import net.donila.friend.platform.PositionText;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.meter.Meter;
import net.donila.friend.mind.Settings;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class Berries extends BerryAccess implements Task {
    static final int RANK = 11;
    static final int VINE_FAR = 8;
    static final double WILL_REACH_FOR = 2.6;
    static final int LONG = 800;
    static final int THEN_TIME_N_FROM = 3;
    static final int PILLAR_TO = 6;
    static final long NOT_TOOK_OUT_TICK = 1200L;
    private Berries.Step step2 = Berries.Step.GO;
    private int with;
    private final Parcel parcel = new Parcel();
    private int trip = -1;
    private boolean firstTime;
    private boolean askedQuestion;
    private boolean willGlow;
    private boolean ate2;
    private boolean ended;
    private Pillar pillar2;
    private int ate;
    private boolean food;
    private int onPrepTop;
    static final int ON_PREP_TOP = 15;
    static final int LIFTS_TICK = 160;
    static final double LIFTS_FAR = 6.0;
    static final String WANTED = "ягоды";
    private long knockedIn = -1L;
    private long liftsWith = -1L;
    private boolean berryDown;
    private boolean inHand;
    private int wait;
    private int pause;
    private int chew;
    private int chew2;
    private static final Map<BoryaEntity, long[]> NEARBY = new WeakHashMap<>();
    private int searchIn = -1073741824;
    private boolean found2;

    private boolean wear(BoryaEntity who) {
        if (!held(who).isEmpty()) {
            costume = who.stow(held(who));
            if (!costume.isEmpty()) {
                hold(who, costume);
                costume = GiftAccess.empty();
                return false;
            }
        }
        costume = Tools.single(inSack);
        hold(who, costume);
        chance(who, 0.0F);
        return true;
    }

    private void remove(BoryaEntity who) {
        if (held(who) == costume) {
            hold(who, GiftAccess.empty());
            chance(who, 2.0F);
            return;
        }
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            if (HouseholdAccess.stack(who, i) == costume) {
                Excess.ACCESS.clear(who, i);
                break;
            }
        }
    }

    @Override
    public String name() {
        return "рвёт ягоды";
    }

    @Override
    public String doing() {
        switch (this.step2) {
            case GO: return "идёт к ягодам";
            case BUILDING: return "строит столб к ягодам";
            case DASHED: return this.ate2 ? "съел ягоду" : "рвёт";
            case PICKS_UP: return "поднимает ягоду";
            case CHEW: return "жуёт ягоду";
            case TAKES_APART: return "разбирает столб";
            default: throw new IllegalStateException(step2.name());
        }
    }

    @Override
    public int rank() {
        return 11;
    }

    static boolean firstTime(BoryaEntity who) {
        return who.met().met2(Lines.MINE_BERRY_WHAT) == 0;
    }

    static boolean hunger(BoryaEntity who) {
        double sated = Eat.satiety(who);
        return sated < 5.0 && Eat.choice(who, sated).isEmpty();
    }

    static boolean hungryNearPatch(BoryaEntity who) {
        if (hunger(who) && Cramped.underGround(HouseholdAccess.world(who), ErrandWorld.block(who))) {
            long[] was = NEARBY.get(who);
            if (was != null && ErrandWorld.age(who) - was[0] < 10L && ErrandWorld.age(who) >= was[0]) {
                return was[1] != 0L;
            }

            boolean exists = vine(HouseholdAccess.world(who), who) != null;
            NEARBY.put(who, new long[]{ErrandWorld.age(who), exists ? 1L : 0L});
            return exists;
        } else {
            return false;
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.ended;
        } else if (!(HouseholdAccess.world(who) != null && Cramped.underGround(HouseholdAccess.world(who), ErrandWorld.block(who)) && Underground.free(who))) {
            return false;
        } else {
            if (Lines.MINE_LUSH.equals(Underground.cave(HouseholdAccess.world(who), ErrandWorld.block(who))) && who.met().met2(Lines.MINE_LUSH) == 0) {
                return false;
            }

            boolean tryName = firstTime(who) && nearPlayer(who, 8.0);
            if (!tryName && !hunger(who)) {
                return false;
            }

            if (ErrandWorld.age(who) - this.searchIn >= 10 || ErrandWorld.age(who) < this.searchIn) {
                this.searchIn = ErrandWorld.age(who);
                this.found2 = vine(HouseholdAccess.world(who), who) != null;
            }

            return this.found2;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.vine = HouseholdAccess.world(who) != null ? vine(HouseholdAccess.world(who), who) : null;
        this.you = Underground.you(who);
        this.with = ErrandWorld.age(who);
        this.firstTime = firstTime(who);
        this.food = hunger(who);
        this.ate = 0;
        this.ended = this.vine == null;
        this.towardVine();
        if (this.ended) {
            this.found2 = false;
            this.searchIn = ErrandWorld.age(who);
        }

        if (!this.ended) {
            who.building3(true);
            who.digBehindBlock(true);
            McFriend.LOGGER.info("Боря: под землёй {} — рву светящиеся ягоды, {}", this.firstTime ? "впервые вижу" : "голоден", PositionText.format(this.vine));
        }
    }

    private void towardVine() {
        this.step2 = Berries.Step.GO;
        this.parcel.reset();
        this.trip = -1;
        this.askedQuestion = false;
        this.willGlow = false;
        this.ate2 = false;
        this.lower = null;
        this.onPrepTop = 0;
        this.knockedIn = -1L;
        this.liftsWith = -1L;
        this.berryDown = false;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended && HouseholdAccess.world(who) != null) {
            if (ErrandWorld.age(who) - this.with > 800 && this.step2 != Berries.Step.TAKES_APART) {
                this.food = false;
                if (this.pillar2 != null) {
                    this.step2 = Berries.Step.TAKES_APART;
                } else {
                    this.ended = true;
                }
            } else if (this.step2 == Berries.Step.TAKES_APART) {
                if (this.pillar2 == null || this.pillar2.takesApart(who, HouseholdAccess.world(who))) {
                    this.pillar2 = null;
                    if (this.berryDown) {
                        this.berryDown = false;
                        this.step2 = Berries.Step.PICKS_UP;
                        this.liftsWith = ErrandWorld.time(who);
                        return;
                    }

                    this.far2(who);
                }
            } else if (this.ate2) {
                if (!who.bubble().my(this)) {
                    this.climbedDownOr(who);
                }
            } else if (this.step2 == Berries.Step.PICKS_UP) {
                this.picksUp(who);
            } else if (this.step2 == Berries.Step.CHEW) {
                this.chew2(who);
            } else if (this.firstTime && this.you != null && who.distanceTo(this.you) > 8.0 && !who.bubble().my(this)) {
                McFriend.LOGGER.info("Боря: ягоды впервые — ты в {} бл, бросаю, иду к тебе", String.format(Locale.ROOT, "%.0f", who.distanceTo(this.you)));
                this.throwName2(who);
            } else {
                if (ripe(who)) {
                    Gaze.eye3(who, center());
                    if (eyeDistance(who) <= 2.6 && (this.step2 != Berries.Step.BUILDING || grounded(who))) {
                        this.dashed(who);
                    } else if (this.step2 == Berries.Step.BUILDING) {
                        if (this.pillar2.ready()) {
                            this.pillar2.hold(who);
                            if (++this.onPrepTop > 15) {
                                this.cannotReach2(who, "достроил столб, а не дотянуться");
                            }
                        } else if (!this.pillar2.building3(who, HouseholdAccess.world(who))) {
                            this.cannotReach2(who, "столб не строится");
                        }
                    } else if (this.parcel.timeTo(who, center(), 1.5)) {
                        this.parcel.noteDown(who);
                        toward = this.lower == null ? this.whereGettingUp(HouseholdAccess.world(who), who) : null;
                        if (toward != null && ErrandWorld.send(who, toward)) {
                            this.trip = who.trip();
                            this.parcel.sentOff(who, center());
                        } else {
                            if (this.lower == null) {
                                this.lower = this.underVine(HouseholdAccess.world(who), who);
                                if (this.lower == null) {
                                    this.cannotReach2(who, "под лозой встать негде");
                                    return;
                                }
                            }

                            if (ErrandWorld.block(who).equals(this.lower) && grounded(who)) {
                                int height = (int) Math.ceil(this.vine.getY() + 0.5 - 2.3000000000000003 - (this.lower.getY() + eyeHeight(who)));
                                this.pillar2 = height > 6 ? null : Pillar.up(who, HouseholdAccess.world(who), Math.max(1, height));
                                if (this.pillar2 == null) {
                                    this.cannotReach2(who, height > 6 ? "высоко, столб в " + height : "столб не поставить");
                                } else {
                                    who.stop();
                                    this.step2 = Berries.Step.BUILDING;
                                    McFriend.LOGGER.info("Боря: ягоды высоко — строю столб в {} под лозой, {}", height, PositionText.format(this.lower));
                                }
                            } else if (!ErrandWorld.send(who, this.lower)) {
                                this.cannotReach2(who, "под лозу не дойти");
                            } else {
                                this.trip = who.trip();
                                this.parcel.sentOff(who, center());
                            }
                        }
                    }
                } else {
                    this.climbedDownOr(who);
                }
            }
        }
    }

    private void dashed(BoryaEntity who) {
        if (this.step2 == Berries.Step.BUILDING && this.pillar2 != null) {
            this.pillar2.hold(who);
        } else {
            who.stop();
        }

        if (!this.askedQuestion) {
            this.askedQuestion = true;
            if (firstTime(who)) {
                this.willGlow = random(who, 6) == 0;
                Set<String> mark2 = this.willGlow ? java.util.Collections.singleton("засвечусь") : java.util.Collections.emptySet();
                if (Remark.say2(who, Lines.MINE_BERRY_WHAT, this, mark2, mark2)) {
                    return;
                }

                this.willGlow = false;
            }
        }

        if (!who.bubble().my(this)) {
            this.withBeat(who);
        }
    }

    private void climbedDownOr(BoryaEntity who) {
        if (this.pillar2 != null) {
            this.step2 = Berries.Step.TAKES_APART;
        } else {
            this.far2(who);
        }
    }

    private void far2(BoryaEntity who) {
        double sated = Eat.satiety(who);
        boolean more = this.food && sated < 7.0 && Eat.choice(who, sated).isEmpty() && ErrandWorld.age(who) - this.with < 800;
        next = more ? vine(HouseholdAccess.world(who), who) : null;
        if (next == null) {
            this.ended = true;
        } else {
            this.vine = next;
            this.firstTime = false;
            this.towardVine();
        }
    }

    private void throwName2(BoryaEntity who) {
        this.firstTime = false;
        this.food = false;
        if (this.pillar2 != null) {
            this.step2 = Berries.Step.TAKES_APART;
        } else {
            this.ended = true;
        }
    }

    private void cannotReach2(BoryaEntity who, String whySo) {
        NOT_TOOK_OUT.put(this.vine, ErrandWorld.time(who) + 1200L);
        McFriend.LOGGER.info("Боря: до ягод в {} не достать — {}", PositionText.format(this.vine), whySo);
        if (this.pillar2 != null && !this.pillar2.block2.isEmpty()) {
            this.step2 = Berries.Step.TAKES_APART;
        } else {
            this.pillar2 = null;
            this.far2(who);
        }
    }

    private void withBeat(BoryaEntity who) {
        HouseholdAccess.swing(who);
        harvest(who);
        this.knockedIn = ErrandWorld.time(who);
        this.liftsWith = this.knockedIn;
        this.berryDown = false;
        this.step2 = Berries.Step.PICKS_UP;
        who.wanted(WANTED, nearbyDrop(center(), LIFTS_FAR), this.knockedIn + LONG);
        McFriend.LOGGER.info("Боря: сбил светящуюся ягоду с лозы {} — подниму и съем", PositionText.format(this.vine));
    }

    private void picksUp(BoryaEntity who) {
        if (this.pillar2 != null) {
            this.pillar2.hold(who);
        }

        BoryaEntity.PickedUp p = who.pickedUp();
        if (p != null && berry(p.what()) && p.whenName() >= this.knockedIn) {
            who.notWanted("ягоды");
            this.beganChew(who);
        } else {
            lying = this.fallen(HouseholdAccess.world(who), who);
            long wait2 = ErrandWorld.time(who) - this.liftsWith;
            if ((lying != null || wait2 <= 20L) && wait2 <= 160L) {
                if (lying != null) {
                    Gaze.eye3(who, lying);
                    if (grounded(lying)) {
                        if (this.pillar2 != null) {
                            if (lying.getY() < who.getY() - 0.6) {
                                McFriend.LOGGER.info("Боря: ягода упала мимо столба — слезаю за ней");
                                this.berryDown = true;
                                this.step2 = Berries.Step.TAKES_APART;
                            }
                        } else {
                            if (who.distanceTo(lying) > 1.2 && this.parcel.timeTo(who, GiftAccess.Thrown.location(lying), 1.5)) {
                                this.parcel.noteDown(who);
                                if (ErrandWorld.send(who, ErrandWorld.block(lying))) {
                                    this.trip = who.trip();
                                    this.parcel.sentOff(who, GiftAccess.Thrown.location(lying));
                                }
                            }
                        }
                    }
                }
            } else {
                who.notWanted("ягоды");
                McFriend.LOGGER.info("Боря: сбитую ягоду не поднял — {}", lying == null ? "её нет" : "не достать, в " + PositionText.format(ErrandWorld.block(lying)));
                this.climbedDownOr(who);
            }
        }
    }

    private void beganChew(BoryaEntity who) {
        this.inSack = GiftAccess.empty();

        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            if (berry(HouseholdAccess.stack(who, i))) {
                this.inSack = HouseholdAccess.stack(who, i);
                break;
            }
        }

        if (this.inSack.isEmpty()) {
            McFriend.LOGGER.info("Боря: поднятой ягоды в мешке нет — без неё");
            this.climbedDownOr(who);
        } else {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
                this.trip = -1;
            }

            this.step2 = Berries.Step.CHEW;
            this.inHand = false;
            this.costume = GiftAccess.empty();
            this.inHand = wear(who);

            this.pause = Settings.get().eatPause();
            this.wait = 0;
            this.chew = 0;
            this.chew2 = Math.max(1, Food.chewTicks(this.inSack) - 1);
            McFriend.LOGGER.info("Боря: поднял светящуюся ягоду — жую");
        }
    }

    private void chew2(BoryaEntity who) {
        if (this.pillar2 != null) {
            this.pillar2.hold(who);
        }

        if (this.wait < this.pause) {
            this.wait++;
            if (this.wait == this.pause && this.inHand) {
                use(who);
            }
        } else if (++this.chew >= this.chew2) {
            if (this.inHand && !who.isUsingItem()) {
                this.tookOffCostume(who);
                this.ate2 = true;
                this.step2 = Berries.Step.DASHED;
            } else {
                if (this.inHand) {
                    stopUsing(who);
                }

                double give = Food.eat(who.bag(), this.inSack);
                Meter satiety = who.meters().get("сытость");
                if (satiety != null) {
                    satiety.add(give);
                }

                who.tired().ate(who);
                burp(who);
                this.tookOffCostume(who);
                this.ate2 = true;
                this.ate++;
                this.step2 = Berries.Step.DASHED;
                McFriend.LOGGER
                    .info(
                        "Боря: съел светящуюся ягоду — сытости прибыло {}, стало {}",
                        String.format(Locale.ROOT, "%.1f", give),
                        String.format(Locale.ROOT, "%.1f", Eat.satiety(who))
                    );
                boolean afterQuestion = who.met().met2(Lines.MINE_BERRY_ATE) == 0 || this.willGlow;
                if (afterQuestion || random(who, 3) == 0) {
                    Set<String> mark2 = this.willGlow ? java.util.Collections.singleton("засвечусь") : java.util.Collections.emptySet();
                    Remark.say2(who, Lines.MINE_BERRY_ATE, this, mark2, mark2);
                }
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended || ErrandWorld.age(who) - this.with > 800 && this.pillar2 == null;
    }

    private void tookOffCostume(BoryaEntity who) {
        this.inSack = GiftAccess.empty();
        if (this.inHand) {
            this.inHand = false;
            if (who.isUsingItem()) {
                stopUsing(who);
            }

            remove(who);
            this.costume = GiftAccess.empty();
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        who.notWanted("ягоды");
        this.tookOffCostume(who);
        who.building3(false);
        who.digBehindBlock(false);
        if (this.vine != null) {
            Gaze.release2(who, center());
        }

        this.vine = null;
        this.you = null;
        this.trip = -1;
        this.pillar2 = null;
        this.lower = null;
        next = toward = null;
        lying = null;
    }

    private enum Step {
        GO,
        BUILDING,
        DASHED,
        PICKS_UP,
        CHEW,
        TAKES_APART;
    }
}
