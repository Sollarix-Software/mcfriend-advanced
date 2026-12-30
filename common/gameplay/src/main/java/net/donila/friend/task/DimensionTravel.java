package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.donila.friend.platform.CompanionTag;
import java.util.function.BiConsumer;
import java.util.function.LongPredicate;
import java.util.function.ToLongBiFunction;

import java.util.UUID;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;


public abstract class DimensionTravel {
    static final double CAUGHT_UP = 10.0;
    static final double STEPPED_TO = 5.0;
    static final int HOLD = 1;
    UUID followTarget;
    UUID traveler;
    boolean homeOnFoot;
    final ErrandWorld.Recipient destination = new ErrandWorld.Recipient();
    boolean youReturn;
    final Set<Long> hold3 = new HashSet<>();
    boolean dragonVictory;
    public static boolean YOU_OUTSIDE_FOR_WALL;

    static void rememberVictory(BoryaEntity who) {
        if (who.met().met2(Lines.MINE_DRAGON) != 0) return;
        who.otherWorld().dragonVictory = true;
        McFriend.LOGGER.info("Боря: дракон в Крае убит, пока ты там — при встрече порадуюсь");
    }

    /** Track only tickets acquired by Borya. Never release a player's forced chunks. */
    final <T> void refreshChunks(BoryaEntity who, Iterable<T> players,
                                  java.util.function.Predicate<T> away,
                                  java.util.function.Function<T, UUID> id, boolean overworld,
                                  int x, int z, ToLongBiFunction<Integer, Integer> pack,
                                  LongPredicate forced, BiConsumer<Long, Boolean> force) {
        boolean needed = homeOnFoot || YOU_OUTSIDE_FOR_WALL;
        for (T player : players) {
            if (away.test(player) && linked(who, id.apply(player))) {
                needed = true;
                break;
            }
        }
        Set<Long> wanted = new HashSet<>();
        if (needed && overworld) {
            for (int dx = -HOLD; dx <= HOLD; ++dx) {
                for (int dz = -HOLD; dz <= HOLD; ++dz) wanted.add(pack.applyAsLong(x + dx, z + dz));
            }
        }
        for (long chunk : wanted) {
            if (!hold3.contains(chunk) && !forced.test(chunk)) {
                force.accept(chunk, true);
                hold3.add(chunk);
            }
        }
        for (long chunk : new HashSet<>(hold3)) {
            if (!wanted.contains(chunk)) {
                force.accept(chunk, false);
                hold3.remove(chunk);
            }
        }
    }

    final void releaseChunks(java.util.function.LongConsumer release) {
        for (long chunk : hold3) release.accept(chunk);
        hold3.clear();
    }

    final void saveTravel(CompanionTag tag) {
        CompanionTag state = new CompanionTag();
        if (followTarget != null) state.putUuid("FollowTarget", followTarget);
        if (homeOnFoot && traveler != null) state.putUuid("PortalTraveler", traveler);
        state.putBoolean("домойПешком", homeOnFoot);
        state.putBoolean("тыВернулся", youReturn);
        state.putBoolean("драконПобеждён", dragonVictory);
        if (destination.target != null) state.putLong("куда", destination.target.asLong());
        state.putLongArray("держу", hold3.stream().mapToLong(Long::longValue).toArray());
        tag.put("mcfriend_другой_мир", state);
    }

    final void loadTravel(CompanionTag tag) {
        if (!tag.contains("mcfriend_другой_мир")) return;
        CompanionTag state = tag.child("mcfriend_другой_мир");
        followTarget = state.uuid("FollowTarget");
        traveler = state.uuid("PortalTraveler");
        homeOnFoot = state.getBoolean("домойПешком");
        youReturn = state.getBoolean("тыВернулся");
        dragonVictory = state.getBoolean("драконПобеждён");
        destination.target = state.contains("куда") ? OtherWorld.unpack(state.getLong("куда")) : null;
        hold3.clear();
        for (long chunk : state.getLongArray("держу")) hold3.add(chunk);
    }

    abstract void holdAtOnceNow(BoryaEntity who);
    abstract void selectHome(BoryaEntity who, ErrandWorld.Recipient target);
    abstract void findTraveler(BoryaEntity who, ErrandWorld.Recipient target);

    public void follow(BoryaEntity who, UUID player) {
        who.flip("ходить за мной", true);
        this.followTarget = player;
        this.homeOnFoot = false;
        this.youReturn = false;
        this.traveler = null;
    }

    public void clearFollowTarget() {
        this.followTarget = null;
    }

    public boolean canFollow(UUID player) {
        return this.followTarget == null || this.followTarget.equals(player);
    }

    final boolean linked(BoryaEntity who, UUID player) {
        if (!net.donila.friend.entity.SharedAccess.orders(who, player)) return false;
        if (who.ownerId().isPresent()) return true;
        if (this.followTarget != null) return this.followTarget.equals(player);
        if (this.homeOnFoot && this.traveler != null) return this.traveler.equals(player);
        return who.tracksPlayer(player);
    }

    public boolean homeOnFoot() {
        return this.homeOnFoot;
    }

    public void youCrossed(BoryaEntity who, UUID player, OtherWorld.World fromWhere, OtherWorld.World whereTo) {
        if (!this.linked(who, player)) return;
        if (whereTo == OtherWorld.World.TOP) {
            if (this.homeOnFoot && fromWhere != OtherWorld.World.TOP) {
                this.traveler = player;
                this.youReturn = true;
                McFriend.LOGGER.info("Боря: ты вернулся из {}, я иду домой — догонишь, пойду с тобой", fromWhere == OtherWorld.World.HELL ? "ада" : "Края");
            }
        } else if (fromWhere == OtherWorld.World.TOP) {
            boolean button = who.switched("ходить за мной");
            boolean inPlaceInMine = who.mine().locked();
            boolean sawOff = who.conduct() != BoryaEntity.SeeOff.NO && Cramped.underGround(ErrandWorld.level(who), ErrandWorld.block(who));
            if (button) {
                who.flip("ходить за мной", false);
            }

            ErrandWorld.Recipient home = new ErrandWorld.Recipient();
            selectHome(who, home);
            if (whereTo == OtherWorld.World.EDGE) {
                this.homeOnFoot = false;
                this.youReturn = false;
                boolean TRANSFER = Teleport.inWorld(who, home.target, "ты ушёл в Край — сразу " + (who.home().home() != null ? "домой" : "к точке появления мира"));
                McFriend.LOGGER.info("Боря: ты в Крае — кнопка {}, {}", button ? "погасла" : "не была", TRANSFER ? "перенёсся" : "перенестись не вышло");
                this.holdAtOnceNow(who);
            } else {
                if (!button && !inPlaceInMine && !sawOff) {
                    McFriend.LOGGER.info("Боря: ты ушёл в ад — живу, как жил");
                } else {
                    this.traveler = player;
                    this.homeOnFoot = true;
                    destination.target = home.target;
                    this.youReturn = false;
                    who.conduct(BoryaEntity.SeeOff.NO);
                    who.stop();
                    McFriend.LOGGER
                        .info(
                            "Боря: ты ушёл в ад ({}) — иду {} пешком, {}",
                            new Object[]{
                                button ? "с кнопкой" : (inPlaceInMine ? "шахта вместе" : "проводы"),
                                who.home().home() != null ? "домой" : "к точке появления",
                                PositionText.format(home.target)
                            }
                        );
                }

                this.holdAtOnceNow(who);
            }
        }
    }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) {
            if (ErrandWorld.age(who) % 10 == 0 && this.homeOnFoot) {
                this.roadHome(who);
            }

            if (ErrandWorld.age(who) % 20 == 0) {
                this.holdAtOnceNow(who);
                this.gladVictory(who);
            }
        }
    }

    private void gladVictory(BoryaEntity who) {
        if (this.dragonVictory) {
            if (who.met().met2(Lines.MINE_DRAGON) > 0) {
                this.dragonVictory = false;
            } else if (!who.isSleeping() && !who.inFaint()) {
                ErrandWorld.Recipient target = new ErrandWorld.Recipient();
                target.player = who.nearbyOwner(CAUGHT_UP);
                if (target.player != null && !target.player.isSpectator() && target.player.isAlive() && ErrandWorld.visible(who, target.player)) {
                    if (Remark.say2(who, Lines.MINE_DRAGON, null)) {
                        who.met().met(Lines.MINE_DRAGON);
                        this.dragonVictory = false;
                        McFriend.LOGGER.info("Боря: ты вернулся из Края с победой — радуюсь");
                    }
                }
            }
        }
    }

    private void roadHome(BoryaEntity who) {
        if (destination.target == null) {
            this.homeOnFoot = false;
        } else {
            double dx = destination.target.getX() + 0.5 - who.getX();
            double dz = destination.target.getZ() + 0.5 - who.getZ();
            if (Math.sqrt(dx * dx + dz * dz) <= STEPPED_TO) {
                this.homeOnFoot = false;
                this.youReturn = false;
                who.stop();
                McFriend.LOGGER.info("Боря: дошёл {} пешком", who.home().home() != null ? "домой" : "до точки появления");
            } else if (this.youReturn) {
                ErrandWorld.Recipient target = new ErrandWorld.Recipient();
                if (traveler != null) findTraveler(who, target);
                if (target.player != null && who.distanceTo(target.player) <= CAUGHT_UP && !who.keepsDistance(ErrandWorld.id(target.player))
                        && ErrandWorld.activePlayer(who, target.player) && ErrandWorld.visible(who, target.player)) {
                    this.homeOnFoot = false;
                    this.youReturn = false;
                    who.stop();
                    this.follow(who, ErrandWorld.id(target.player));
                    who.behindMeFromHere(ErrandWorld.block(target.player), ErrandWorld.time(who));
                    boolean willSay = Remark.say2(who, Lines.MINE_RETURN, null);
                    McFriend.LOGGER.info("Боря: ты догнал меня по дороге домой — снова «иди за мной»{}", willSay ? ", рад" : "");
                }
            }
        }
    }

    public int hold2() {
        return this.hold3.size();
    }
}
