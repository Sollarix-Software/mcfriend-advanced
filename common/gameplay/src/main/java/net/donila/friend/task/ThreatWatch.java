package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Player defence, delayed warnings and guard attention based on shared enemy memory. */
public abstract class ThreatWatch<E, M extends E, P extends E, V, B> extends EnemyMemory<M, V> {
    private static final double FRIEND_RANGE = 16.0;

    static boolean behindPlayer(double gazeX, double gazeZ, double dx, double dz) {
        double gazeLength = Math.hypot(gazeX, gazeZ);
        double distance = Math.hypot(dx, dz);
        if (gazeLength < 1.0E-4 || distance < 1.0E-4) return false;
        return (gazeX * dx + gazeZ * dz) / (gazeLength * distance) < Math.cos(Math.toRadians(BEHIND_US_CORNER));
    }

    static boolean betweenGlances(long elapsed) {
        return elapsed % (GLANCES_ON_PREP + GLANCES_PAUSE) >= GLANCES_ON_PREP;
    }

    M protectOwner(BoryaEntity who, boolean engaged) {
        P player = owner(who, CombatSession.ON_PREP_YOU_DAT);
        boolean helpOwner = player != null && activePlayer(who, player) && !who.keepsDistance(playerId(player));
        M attacker = helpOwner ? onPrepYouDat(player) : null;
        if (attacker != null && !engaged && !saw2(attacker)) attacker = null;
        // In shared mode nearbyOwner can simply be the closest stranger.
        if (attacker != null && who.ownerId().isPresent()) return attacker;
        M danger = friendAttacker(who);
        if (danger != null || !helpOwner) return danger;
        if (attacker != null) return attacker;
        M recent = lastAttacked(player);
        return recent != null && attackAge(player) <= FIGHT_HIM && alive(recent)
            && hostile(recent) && saw2(recent) ? recent : null;
    }

    // A friend's own attacks never nominate a target. Intervene only while a
    // known hostile is actually targeting them, even if the owner is absent.
    private M friendAttacker(BoryaEntity who) {
        M nearest = null;
        double best = Double.MAX_VALUE;
        for (M mob : angry2) {
            if (!alive(mob) || removed(mob) || !sameWorld(who, mob) || distance(mob, who) > FRIEND_RANGE) continue;
            P victim = asPlayer(target(mob));
            if (victim == null || !who.isFriend(playerId(victim)) || !activePlayer(who, victim)
                    || playerRange(who, victim) > FRIEND_RANGE || !saw2(mob) || !hostile(mob)) continue;
            double gap = playerSquared(mob, victim);
            if (gap < best) {
                nearest = mob;
                best = gap;
            }
        }
        return nearest;
    }

    boolean mayEngage(BoryaEntity who, M mob) {
        return CombatPlan.enabled(who) && !net.donila.friend.meter.Tiredness.tired(who)
            && manageable(who, mob) && !(who.wounded() && isPlayer(target(mob)) && closeRange(mob))
            && !who.inPathHome();
    }

    boolean immediateThreat(BoryaEntity who) {
        M enemy = aim(who);
        return enemy != null && (distance(enemy, who) <= CombatSession.FIGHTS_OFF_NEAREST || who.hurtTime > 0);
    }

    static boolean nearerTarget(double alternativeSquared, double currentSquared) {
        return Math.sqrt(alternativeSquared) < Math.sqrt(currentSquared) - STOCK;
    }

    static boolean playerSelectorMismatch(ClassCastException exception, Class<?> player, Class<?> serverPlayer) {
        String message = exception.getMessage();
        if (message == null) return exception.getStackTrace().length == 0;
        return message.contains(BoryaEntity.class.getName())
            && (message.contains(player.getName()) || message.contains(serverPlayer.getName()));
    }

    static Set<String> tags(String group, String detail, boolean trident) {
        if (group.isEmpty()) return java.util.Collections.emptySet();
        Set<String> tags = new java.util.HashSet<>();
        tags.add(group);
        if (detail != null) tags.add(detail);
        if (trident) tags.add(TRIDENT);
        return tags;
    }

    static double attackRange(boolean bow, boolean crossbow) {
        return bow ? 15.0 : crossbow ? 8.0 : 10.0;
    }

    List<M> byBurrow(BoryaEntity who, P you) {
        List<M> who2 = new ArrayList<>();

        for (M m : this.angry2) {
            if (alive(m) && (target(m) == who || distance(m, who) <= 16.0 && height(m) >= who.getY() - 3.0 && playerSees(you, m))) {
                who2.add(m);
            }
        }

        return who2;
    }

    public M angryNearby(E who, double far) {
        for (M m : this.angry2) {
            if (alive(m) && sameDimension(m, who) && !(distanceFrom(m, who) > far)) {
                Long with = this.listen.get(id(m));
                if (this.noticed2(m) || this.saw2(m) || with != null && this.now2 - with <= REMEMBERS) {
                    return m;
                }
            }
        }

        return null;
    }

    public M inHome(BoryaEntity who, Set<B> place2) {
        for (M m : this.angry2) {
            if (alive(m) && place2.contains(feet(m)) && canSee(m, who)) {
                return m;
            }
        }

        return null;
    }

    public M onPrepYouDat(P you) {
        M nearest2 = null;
        double nearest = Double.MAX_VALUE;

        for (M m : this.angry2) {
            if (alive(m) && target(m) == you && this.know(m)) {
                double far = playerSquared(m, you);
                if (far < nearest) {
                    nearest = far;
                    nearest2 = m;
                }
            }
        }

        return nearest2;
    }

    @Override void atLook(BoryaEntity who) {
        if (!Faint.lying(who) && !Foe.lying(who) && !who.perished() && !who.isSleeping()) {
            P you = owner(who, WATCHES_OVER);
            if (you == null) {
                this.youBrawl = false;
            } else {
                int hitLongAgo = attackAge(you);
                M beaten = lastAttacked(you);
                if (beaten != null && hitLongAgo <= FORGETS) {
                    this.youBeat.merge(id(beaten), this.now2 - hitLongAgo, Math::max);
                }

                for (M m : this.angry2) {
                    if (alive(m) && target(m) == you && this.know(m)) {
                        UUID who2 = id(m);
                        if (!this.behindYouDat.containsKey(who2)) {
                            this.behindYouDat.put(who2, this.now2);
                        }

                        if (this.now2 - this.behindYouDat.get(who2) >= REACTION) {
                            if (distance(m, who) < 8.0 && !(who.tasks().current() instanceof Foe) && this.frightBehindYouDat.add(who2)) {
                                who.eyes().antic(5, 1.0F);
                            }

                            if (!this.warned.containsKey(who2)
                                && !this.youBeat.containsKey(who2)
                                && distanceFrom(m, you) <= BEHIND_US_NEAREST
                                && behind(you, m)
                                && seesPlayer(m, you)
                                && !engaged(who, m)) {
                                this.behindUsYouDat(who, m);
                            } else {
                                this.bySawBehindUs.remove(who2);
                            }
                        }
                    }
                }

                M m = lastAttacked(you);
                if (m != null && hostile(m)
                    && attackAge(you) <= FIGHT_HIM
                    && distance(m, who) <= 16.0
                    && (this.saw2(m) || aheadPlayer(who, you))) {
                    boolean self = who.fightHimNow()
                        || (Fight.always || OpenSkills.fight()) && !Fight.disabled(who) && manageable(who, m);
                    if (!self) {
                        Remark.say2(who, Lines.FIGHT_HOLD, null);
                    }

                    if (!this.youBrawl) {
                        McFriend.LOGGER.info("Боря: ты дерёшься рядом — {}", species(m));
                    }

                    this.youBrawl = true;
                }

                if (this.youBrawl && !this.angryBy(you) && !(who.tasks().current() instanceof Foe)) {
                    this.youBrawl = false;
                    McFriend.LOGGER.info("Боря: злые у тебя кончились — гляну на тебя");
                    afterBrawl(who, you);
                }
            }
        }
    }

    private void behindUsYouDat(BoryaEntity who, M m) {
        UUID who2 = id(m);
        if (turns(who, m) && visible(who, m)) {
            this.bySawBehindUs.putIfAbsent(who2, this.now2);
            if (this.now2 - this.bySawBehindUs.get(who2) >= REACTION && Remark.say2(who, Lines.FIGHT_BEHIND_US, null, details(m))) {
                this.warned.put(who2, this.now2);
                this.bySawBehindUs.remove(who2);
            }
        } else {
            this.bySawBehindUs.remove(who2);
            if (who.guardsMay() && !who.fightHimNow()) {
                Long with = this.turnedBehindYouDat.get(who2);
                if (with == null) {
                    McFriend.LOGGER.info("Боря: злой у тебя за спиной, а я его не вижу — оборачиваюсь ({})", species(m));
                    this.turnedBehindYouDat.put(who2, this.now2);
                    with = this.now2;
                }

                if (this.now2 - with < TURNED_BEHIND_YOU_DAT) {
                    flinch(who, m);
                }
            }
        }
    }

    boolean angryBy(P you) {
        for (M m : this.angry2) {
            if (alive(m) && this.know(m)) {
                Object onPrep = target(m);
                if (onPrep == you || onPrep instanceof BoryaEntity || distanceFrom(m, you) <= 8.0) {
                    return true;
                }
            }
        }

        return false;
    }

    @Override void guardsEye(BoryaEntity who) {
        M whomGen = this.guards;
        boolean may = who.guardsMay() && !Foe.lying(who) && !Faint.lying(who) && !Follow.onPrepMove(who);
        if (whomGen != null && (!alive(whomGen) || removed(whomGen) || !may)) {
            whomGen = null;
        }

        this.pause = false;
        if (whomGen != null && this.calm(who, whomGen)) {
            if (this.glancesOnPrep != whomGen) {
                this.glancesOnPrep = whomGen;
                this.glancesWith = this.now2;
            }

            this.pause = betweenGlances(now2 - glancesWith);
        } else {
            this.glancesOnPrep = null;
        }

        E eyes = this.pause ? null : whomGen;
        if (this.guards == null && may && this.unseenWith >= 0L && this.now2 - this.unseenWith >= NOT_SAW_YOU_DAT) {
            P you = owner(who, WATCHES_OVER);
            if (you != null && visiblePlayer(who, you)) {
                eyes = you;
            }
        }

        guard(who, eyes);
    }

    @Override boolean calm(BoryaEntity who, M m) {
        Object onPrep = target(m);
        return !(isPlayer(onPrep)) && !(onPrep instanceof BoryaEntity) && !fusing(m)
            ? Foe.sidHome(who) || !this.approach2(m) && (distance(m, who) > CALM_FAR || this.sides(m))
            : false;
    }

    public String whySoNotGuards(BoryaEntity who) {
        M nearest2 = null;
        double nearest = Double.MAX_VALUE;

        for (M m : this.angry2) {
            if (alive(m) && !removed(m) && sameWorld(who, m) && distance(m, who) < nearest) {
                nearest = distance(m, who);
                nearest2 = m;
            }
        }

        if (nearest2 == null) {
            return "";
        } else if (this.pause && this.guards != null) {
            return name(guards) + ": спокойный — поглядывает";
        } else {
            String who2 = name(nearest2) + ": ";
            String cannot = who.whySoNotGuards();
            if (!cannot.isEmpty()) {
                return who2 + "нельзя — " + cannot;
            } else if (Foe.lying(who) || Faint.lying(who)) {
                return who2 + "нельзя — лежит";
            } else if (hidden(nearest2)) {
                return who2 + "невидимый";
            } else if (nearest > GUARDS) {
                return who2 + "дальше 32";
            } else if (!this.know(nearest2)) {
                return who2 + "не знает — не видел и не слышал 10 с";
            } else {
                return visible(who, nearest2) ? who2 + "ещё не выбрал" : who2 + "не видно";
            }
        }
    }

    abstract double height(M mob);
    abstract boolean playerSees(P you, M mob);
    abstract boolean sameDimension(M mob, E entity);
    abstract double distanceFrom(M mob, E entity);
    abstract B feet(M mob);
    abstract double playerSquared(M mob, P you);
    abstract P owner(BoryaEntity who, double radius);
    abstract P asPlayer(Object target);
    abstract UUID playerId(P player);
    abstract boolean activePlayer(BoryaEntity who, P player);
    abstract double playerRange(BoryaEntity who, P player);
    abstract boolean closeRange(M mob);
    abstract int attackAge(P you);
    abstract M lastAttacked(P you);
    abstract boolean behind(P you, M mob);
    abstract boolean seesPlayer(M mob, P you);
    abstract boolean engaged(BoryaEntity who, M mob);
    abstract boolean hostile(M mob);
    abstract boolean aheadPlayer(BoryaEntity who, P you);
    abstract boolean manageable(BoryaEntity who, M mob);
    abstract String species(M mob);
    abstract void afterBrawl(BoryaEntity who, P you);
    abstract boolean turns(BoryaEntity who, M mob);
    abstract Set<String> details(M mob);
    abstract void flinch(BoryaEntity who, M mob);
    abstract boolean visiblePlayer(BoryaEntity who, P you);
    abstract void guard(BoryaEntity who, E entity);
    boolean isPlayer(Object target) { return asPlayer(target) != null; }
    abstract String name(M mob);

    static <T> boolean alternative(T goal, boolean player, java.util.function.Supplier<T> closestPlayer,
                                   java.util.function.Supplier<T> closestCompanion,
                                   java.util.function.ToDoubleFunction<T> distance) {
        T other;
        if (goal instanceof BoryaEntity) {
            if (Foe.runTowardYou((BoryaEntity)(Object)goal)) return false;
            other = closestPlayer.get();
        } else if (player) {
            other = closestCompanion.get();
        } else {
            return false;
        }
        return other != null && nearerTarget(distance.applyAsDouble(other), distance.applyAsDouble(goal));
    }

    static <T> T recentAttacker(T mob, int age, java.util.function.Predicate<T> angry) {
        return mob != null && angry.test(mob) && age <= 10 ? mob : null;
    }

    static boolean hostileNow(boolean active, java.util.function.BooleanSupplier replay,
                              java.util.function.BooleanSupplier threat, boolean monster,
                              java.util.function.BooleanSupplier pacified) {
        return active && !replay.getAsBoolean() && (threat.getAsBoolean() || monster && !pacified.getAsBoolean());
    }

    static boolean armed(boolean ranged, boolean witch, java.util.function.BooleanSupplier main,
                         java.util.function.BooleanSupplier offhand) {
        return ranged && (witch || main.getAsBoolean() || offhand.getAsBoolean());
    }

    static boolean calmSpider(boolean spider, java.util.function.BooleanSupplier idle,
                              java.util.function.DoubleSupplier brightness) {
        return spider && idle.getAsBoolean() && brightness.getAsDouble() >= 0.5;
    }
}
