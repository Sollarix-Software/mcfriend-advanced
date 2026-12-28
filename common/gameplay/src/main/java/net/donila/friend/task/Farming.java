package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.BranchPerks;
import net.donila.friend.skills.BranchEvents;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.SkillTiers;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Уход за грядками: сбор урожая, арбузов/тыкв и тростника, посев и вскапывание мотыгой. */
public final class Farming extends GardenAccess implements Task {
    static final int RANK = 2;
    private static final double TOOK_OUT = 6.25;

    enum Work {
        WITH_TAKE,
        PICK_TOMATO,
        GATHER_WILD,
        FRUIT,
        REEDS,
        PLANTED,
        TILL,
        SEEDS_FROM_CHEST,
        HOE_FROM_CHEST
    }

    private Goal goals2;
    private int wait;
    private int made;
    private int onPrepPoints;
    private long trackTimeN;
    private long noChestTo;
    private long sayNoAfter;
    private boolean willSay;
    private final Parcel parcel = new Parcel();
    private final ToTheChest toChest = new ToTheChest();

    @Override
    public String name() {
        return "помогает на грядках";
    }

    @Override
    public String doing() {
        return this.goals2 == null ? "" : PositionText.format(this.goals2.where());
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!OpenSkills.garden() || !HouseholdChests.mayWork(who)) {
            return false;
        }
        if (HouseholdAccess.world(who) == null) {
            return false;
        }
        boolean ask = who.askedBed2();
        if (!ask && ErrandWorld.time(who) < this.trackTimeN) {
            return false;
        }
        if (HouseholdChests.center(who) == null) {
            return false;
        }

        Goal foundItem = this.foundGoals(who, ask);
        if (foundItem == null) {
            if (ask) {
                who.resetRequestWordBed();
                this.sayNotGrip(who);
            }
            return false;
        }
        this.goals2 = foundItem;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.made = 0;
        this.tomatoes = 0;
        this.rejected.clear();
        this.wait = 0;
        this.willSay = false;
        this.parcel.reset();
        if (this.goals2 != null && (this.goals2.task2() == Work.SEEDS_FROM_CHEST || this.goals2.task2() == Work.HOE_FROM_CHEST)) {
            this.toChest.began2(who, this.goals2.where());
        } else if (Remark.say2(who, Lines.FARMING, this)) {
            this.willSay = true;
        }
        McFriend.LOGGER.info("Боря: пошёл помогать на грядках (цель {}, дело {})",
            this.goals2 == null ? "-" : PositionText.format(this.goals2.where()),
            this.goals2 == null ? "-" : this.goals2.task2());
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.goals2 == null || HouseholdAccess.world(who) == null) {
            return;
        }

        if (this.goals2.task2() == Work.SEEDS_FROM_CHEST || this.goals2.task2() == Work.HOE_FROM_CHEST) {
            int howMany = this.goals2.task2() == Work.SEEDS_FROM_CHEST ? 16 : 1;
            ToTheChest.Result result = this.toChest.tick(HouseholdAccess.world(who), who, boxN -> HouseholdChests.takeFromBoxN(who, boxN, goals2.task2() == Work.SEEDS_FROM_CHEST ? THIS_SEEDS : THIS_HOE, howMany));
            if (result == ToTheChest.Result.GO) {
                return;
            }
            if (result == ToTheChest.Result.NOT_STEPPED_TO) {
                this.noChestTo = ErrandWorld.time(who) + 400L;
            }
            this.nextGoals(who);
            return;
        }

        if (!goalsCurrent(HouseholdAccess.world(who), who, this.goals2)) {
            this.nextGoals(who);
            return;
        }

        if (distance(who, goals2.where()) > TOOK_OUT) {
            toward(parcel, who, goals2.where(), 1.5);
            return;
        }
        who.stop();
        HouseholdAccess.look(who, goals2.where());
        if (!this.willSay && Remark.say2(who, Lines.FARMING, this)) {
            this.willSay = true;
        }

        if (this.wait > 0) {
            this.wait--;
            return;
        }

        if (this.goals2.task2() == Work.PICK_TOMATO || this.goals2.task2() == Work.GATHER_WILD) {
            if (!this.harvestDelight(HouseholdAccess.world(who), who, this.goals2)) {
                this.rejected.add(goals2.where());
                this.nextGoals(who);
                return;
            }
        } else {
            this.done(HouseholdAccess.world(who), who, this.goals2);
        }
        this.made++;
        this.onPrepPoints++;
        if (this.onPrepPoints >= 2) {
            this.onPrepPoints = 0;
            BranchEvents.earned2(who, OpenSkills.GARDEN, 1);
        }

        if (this.made >= this.limitBehindTimeN()) {
            this.goals2 = null;
            return;
        }
        this.wait = this.pauseActions();
        this.nextGoals(who);
    }

    @Override
    public void end(BoryaEntity who) {
        if (HouseholdAccess.world(who) != null) {
            this.toChest.closes2(HouseholdAccess.world(who));
            if (this.tomatoes > 0) {
                who.diary().write(ErrandWorld.time(who), "собрал помидоры", "Кусты оставил расти", "", this.tomatoes, "Farmer’s Delight");
            }
            this.rejected.clear();
            int lvl = SkillTiers.tier(OpenSkills.GARDEN);
            long pause = Math.max(40L, 140L - lvl * 20L);
            if (BranchPerks.exists(OpenSkills.GARDEN, BranchPerks.HOE_IRON)) {
                pause = (long)(pause * 0.8);
            }
            if (BranchPerks.exists(OpenSkills.GARDEN, BranchPerks.HOE_MASTER)) {
                pause = (long)(pause * 0.75);
            }
            if (OpenSkills.opens(OpenSkills.BORYA, BoryaSkills.BED)) {
                pause = (long)(pause * 0.9);
            }
            this.trackTimeN = ErrandWorld.time(who) + pause;
        }
        who.resetRequestWordBed();
        this.goals2 = null;
        this.parcel.reset();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.goals2 == null;
    }

    private void nextGoals(BoryaEntity who) {
        this.goals2 = HouseholdChests.center(who) == null ? null : this.foundGoals(who, who.askedBed2());
        if (this.goals2 != null && (this.goals2.task2() == Work.SEEDS_FROM_CHEST || this.goals2.task2() == Work.HOE_FROM_CHEST)) {
            this.toChest.began2(who, this.goals2.where());
        }
        this.parcel.reset();
    }

    private Goal foundGoals(BoryaEntity who, boolean ask) {
        int r = 5 + SkillTiers.tier(OpenSkills.GARDEN);
        boolean existsSeeds = HouseholdChests.existsInSack(who, THIS_SEEDS);
        boolean canDig2 = BranchPerks.exists(OpenSkills.GARDEN, BranchPerks.HOE_STONE);
        boolean existsHOE = canDig2 && HouseholdChests.existsInSack(who, THIS_HOE);

        Fields fields = scan(who, r, existsSeeds, canDig2, ask);
        if (fields.delight != null && fields.delightDistance <= fields.dRipe) return fields.delight;
        if (fields.ripe != null) return new Goal(fields.ripe, Work.WITH_TAKE);
        if (fields.fruit != null) return new Goal(fields.fruit, Work.FRUIT);
        if (fields.reeds != null) return new Goal(fields.reeds, Work.REEDS);
        if (fields.empty != null) {
            if (existsSeeds) {
                return new Goal(fields.empty, Work.PLANTED);
            }
            if (ErrandWorld.time(who) >= this.noChestTo) {
                Goal chest = supplies(who, Work.SEEDS_FROM_CHEST);
                if (chest != null) {
                    return chest;
                }
                this.noChestTo = ErrandWorld.time(who) + 400L;
            }
            if (ask) {
                this.sayNotGrip(who);
            }
        }
        if (fields.underHoe != null) {
            if (existsHOE) {
                return new Goal(fields.underHoe, Work.TILL);
            }
            if (ErrandWorld.time(who) >= this.noChestTo) {
                Goal chest = supplies(who, Work.HOE_FROM_CHEST);
                if (chest != null) {
                    return chest;
                }
                this.noChestTo = ErrandWorld.time(who) + 400L;
            }
        }
        return null;
    }

    private void sayNotGrip(BoryaEntity who) {
        if (ErrandWorld.time(who) >= this.sayNoAfter && Remark.say2(who, Lines.FARMING_NO, this)) {
            this.sayNoAfter = ErrandWorld.time(who) + 1200L;
        }
    }

    private int limitBehindTimeN() {
        return 3 + SkillTiers.tier(OpenSkills.GARDEN);
    }

    private int pauseActions() {
        if (BranchPerks.exists(OpenSkills.GARDEN, BranchPerks.HOE_MASTER)) {
            return 2;
        }
        if (BranchPerks.exists(OpenSkills.GARDEN, BranchPerks.HOE_IRON)) {
            return 4;
        }
        return 6;
    }

    static double chanceNSaveItSeeds() {
        if (BranchPerks.exists(OpenSkills.GARDEN, BranchPerks.HOE_MASTER)) {
            return 0.50;
        }
        if (BranchPerks.exists(OpenSkills.GARDEN, BranchPerks.HOE_DIAMOND)) {
            return 0.30;
        }
        return 0.0;
    }
}
