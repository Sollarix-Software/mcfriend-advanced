package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Ears;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Sounds;
abstract class BlastResponse extends BlastInputs implements Task {
    static final int RANK = 51;
    static final double NEARBY = 6.0;
    static final int LIGHTNING_DELAY = 3;
    static final double JUMP_AWAY = 0.28;
    static final double JUMP_UP = 0.32;
    static final double JUMP_FAR = 1.6;
    static final double FUSE_FAR = 10.0;
    static final double PLACEMENT_RANGE = 8.0;
    static final double PLACEMENT_RETREAT = 4.5;
    static final double ALONG_FAR = 15.0;
    static final double RUN_TO = 20.0;
    static final double WANTED_ALONG_FAR = 9.0;
    static final double WANTED_TO = 13.0;
    static final int NOTICED = 2;
    static final int HEAR_FUSE = 8;
    static final int HEAR_TNT = 15;
    static final int SQUINTS = 40;
    static final int FLINCH = 12;
    static final int ALONG_RETURN = 24;
    static final int ACTS_BRAVE_LOOK = 60;
    static final int ACTS_BRAVE_SILENT = 20;
    static final int HID_SID = 600;
    static final double ALONG_STEPPED_TO = 3.5;
    static final int ALONG_LOOK = 15;
    static final int ON_PREP_YOU_DAT_NOT_LATER = 40;
    static final int BED_FAR = 12;
    static final int RIVER_FAR = 16;
    static final int AFTER_LOOK = 30;
    static final int CREEPER_LOOK = 60;
    static final int TURN_MORE = 30;
    static final int RUN_TICK = 120;
    static final int HOLD_OUT = 30;
    static final int ATTEMPTS = 24;
    private Move move2 = Move.READY;
    private Lines.Phrase phrase;
    private String whySo = "";
    private int piece3 = -1;
    private int gaze = 0;
    private int wait2;
    private int say;
    private boolean onPrepYouDat;
    private int trip = -1;
    private long noticedIn;

    @Override
    public String name() {
        return "грохот";
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public String doing() {
        return this.move2.word;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        return who.ears().exists(now2, z2 -> thunder(z2, now2) || ourFuse(who, z2) != null || (!who.isSleeping() && isPlacedTnt(who, z2)))
            || findFuse(who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.reset();
        long now2 = ErrandWorld.time(who);
        if (this.interceptFuse(who, now2)) return;
        Ears.Sound thunder = who.ears().take2(now2, z2 -> thunder(z2, now2));
        if (thunder != null) {
            this.thunder(who, thunder, explosion(thunder), true);
            return;
        }

        if (!who.isSleeping()) {
            Ears.Sound setDown = who.ears().take2(now2, z2 -> isPlacedTnt(who, z2));
            if (setDown != null) {
                this.noticePlacedTnt(who, setDown);
                return;
            }
        }

        this.move2 = Move.READY;
    }

    @Override
    public void tick(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        if (this.tnt != null && this.tnt.isAlive()) {
            this.where = ErrandWorld.position(this.tnt);
        }

        switch (this.move2) {
            case FUSE_LISTEN:
            case FUSE_BEHIND_WALL:
            case FUSE_NOTICED:
            case FUSE_RUN:
            case FUSE_WAIT:
                if (this.bang(who, now2)) {
                    return;
                }
                break;
            default:
                if (this.interceptFuse(who, now2)) {
                    return;
                }
                this.stillThunder(who, now2);
        }

        switch (this.move2) {
            case SAY:
                this.say(who);
                break;
            case ACTS_BRAVE_LOOK:
                if (--this.wait2 <= 0) {
                    viewer = player(who);
                    if (viewer != null) {
                        who.eyes().look2(viewer);
                    }

                    this.move2 = Move.ACTS_BRAVE_TOWARD_YOU_DAT;
                    this.wait2 = 50;
                }
                break;
            case ACTS_BRAVE_TOWARD_YOU_DAT:
                if (this.wait2 > 20 && (who.eyes().onPrepGoals() || this.wait2 == 21)) {
                    this.wait2 = 21;
                    who.eyes().antic(10, 1.0F + this.phrase.runThrough(0));
                    this.gaze = 10;
                }

                if (--this.wait2 <= 0) {
                    this.say2(who, this.phrase, this.whySo);
                }
                break;
            case HID_RUN:
                if (!this.go2(who) || --this.wait2 <= 0) {
                    this.became(who);
                    who.sneaks(true);
                    this.move2 = Move.HID_SID;
                    this.wait2 = 600;
                }
                break;
            case HID_SID:
                viewer = player(who);
                if (viewer != null && viewer.distanceTo(who) <= 3.5) {
                    who.eyes().look2(viewer);
                    this.move2 = Move.HID_FOUND;
                    this.wait2 = 45;
                    return;
                }

                if (--this.wait2 <= 0) {
                    who.sneaks(false);
                    this.move2 = Move.READY;
                }
                break;
            case HID_FOUND:
                if (this.wait2 > 15 && (who.eyes().onPrepGoals() || this.wait2 == 16)) {
                    this.wait2 = 16;
                }

                if (--this.wait2 <= 0) {
                    who.sneaks(false);
                    this.finishedSaying(who, true, "спрятался от молнии, а ты подошёл");
                }
                break;
            case TOWARD_BED:
                if (!this.go2(who) || --this.wait2 <= 0) {
                    this.became(who);
                    who.eyes().look2(ErrandWorld.center(this.bed), false);
                    who.eyes().antic(3, 3.0F);
                    this.gaze = 3;
                    this.move2 = Move.BY_BED;
                    this.wait2 = 30;
                }
                break;
            case BY_BED:
                if (who.eyes().onPrepGoals() || --this.wait2 <= 0) {
                    this.finishedSaying(who, false, "хотел спрятаться под кровать от молнии");
                }
                break;
            case FUSE_LISTEN:
                if (this.tnt == null || removed(this.tnt)) {
                    this.move2 = Move.HOLD_OUT;
                    this.wait2 = 30;
                    return;
                }

                if (urgentFuse(who)) {
                    this.bySaw(who);
                } else if (this.saw2(who) || who.eyes().onPrepGoals() || --this.wait2 <= 0) {
                    this.noticed(who);
                }
                break;
            case FUSE_BEHIND_WALL:
                if (this.tnt == null || removed(this.tnt)) {
                    this.move2 = Move.HOLD_OUT;
                    this.wait2 = 30;
                    return;
                }

                this.bySaw(who);
                break;
            case FUSE_NOTICED:
                if (this.tnt == null || removed(this.tnt)) {
                    this.move2 = Move.HOLD_OUT;
                    this.wait2 = 30;
                    return;
                }

                who.eyes().look2(this.where, false);
                if (urgentFuse(who) || now2 - this.noticedIn >= 2L) {
                    this.bySaw(who);
                }
                break;
            case FUSE_RUN:
                if (this.tnt == null || removed(this.tnt)) {
                    if (this.go2(who)) {
                        who.stop();
                    }

                    this.became(who);
                    this.move2 = Move.HOLD_OUT;
                    this.wait2 = 30;
                    return;
                }

                if (!this.go2(who) || --this.wait2 <= 0) {
                    this.became(who);
                    this.move2 = Move.FUSE_WAIT;
                }
                break;
            case FUSE_WAIT:
                who.eyes().look2(this.where, false);
                if (this.tnt == null || removed(this.tnt)) {
                    this.move2 = Move.HOLD_OUT;
                    this.wait2 = 30;
                }
                break;
            case HEAR_PLACED_TNT:
                if (!this.placedTntExists(who)) {
                    this.move2 = Move.HOLD_OUT;
                    this.wait2 = 15;
                    return;
                }

                who.eyes().look2(this.where, false);
                if (who.eyes().onPrepGoals() || --this.wait2 <= 0) {
                    this.sawPlacedTnt(who);
                }
                break;
            case RETREAT_FROM_TNT:
                if (!this.placedTntExists(who)) {
                    if (this.go2(who)) {
                        who.stop();
                    }

                    this.became(who);
                    this.move2 = Move.HOLD_OUT;
                    this.wait2 = 15;
                    return;
                }

                if (!this.go2(who) || --this.wait2 <= 0) {
                    this.became(who);
                    if (this.setFire != null && this.setFire.isAlive()) {
                        who.eyes().look2(this.setFire);
                    } else {
                        who.eyes().look2(this.where, false);
                    }

                    this.move2 = Move.WATCH_PLACED_TNT;
                    this.wait2 = 40;
                }
                break;
            case WATCH_PLACED_TNT:
                if (!this.placedTntExists(who)) {
                    this.move2 = Move.HOLD_OUT;
                    this.wait2 = 15;
                    return;
                }

                this.say++;
                this.faceSkinAlongPiece(who);
                if (!this.onPrepYouDat && this.phrase != null && this.phrase.youDat() && this.say >= 12) {
                    viewer = this.setFire != null && this.setFire.isAlive() ? this.setFire : player(who);
                    if (viewer != null) {
                        who.eyes().look2(viewer);
                    }
                    this.onPrepYouDat = true;
                }

                if (!who.bubble().say() && --this.wait2 <= 0) {
                    this.move2 = Move.HOLD_OUT;
                    this.wait2 = 15;
                }
                break;
            case AFTER_BLAST:
                if (--this.wait2 <= 0) {
                    if (this.setFire != null && this.setFire.isAlive()) {
                        who.eyes().look2(this.setFire);
                    }

                    this.move2 = Move.AFTER_TOWARD_YOU_DAT;
                    this.wait2 = 30;
                }
                break;
            case AFTER_TOWARD_YOU_DAT:
                if (who.eyes().onPrepGoals() || --this.wait2 <= 0) {
                    this.after(who, now2);
                }
                break;
            case CREEPER_DASHED:
                if (--this.wait2 <= 0 || dangerousNearby(who)) {
                    this.move2 = Move.READY;
                }
                break;
            case HOLD_OUT:
                if (!who.isSleeping()) {
                    Ears.Sound setDown = who.ears().take2(now2, z2 -> isPlacedTnt(who, z2));
                    if (setDown != null) {
                        this.noticePlacedTnt(who, setDown);
                        return;
                    }
                }

                if (--this.wait2 <= 0) {
                    this.move2 = Move.READY;
                }
            case READY:
        }
    }

    public static boolean lookOnPrepBlast(BoryaEntity who) {
        Task active = who.tasks().current();
        return active instanceof BlastResponse && ((BlastResponse)active).move2 == Move.CREEPER_DASHED
            || who.ears().exists(ErrandWorld.time(who), BlastInputs::explosion);
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.go2(who)) {
            who.stop();
        }

        who.runsAway(false);
        who.withoutShovel(false);
        who.sneaks(false);
        who.eyes().release2();
        if (this.gaze != 0) {
            who.eyes().extinguish(this.gaze);
        }

        this.reset();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.move2 == Move.READY;
    }

    private void reset() {
        this.move2 = Move.READY;
        this.kind = null;
        this.where = null;
        this.phrase = null;
        this.whySo = "";
        this.piece3 = -1;
        this.gaze = 0;
        this.wait2 = 0;
        this.say = 0;
        this.onPrepYouDat = false;
        this.trip = -1;
        this.bed = null;
        this.sheltered2 = null;
        this.tnt = null;
        this.placedTntBlock = null;
        this.placedCart = null;
        this.setFire = null;
        candidate = null;
        viewer = null;
        target = null;
        cell = null;
    }

    private static boolean thunder(Ears.Sound z2, long now2) {
        return explosion(z2) && !Fight.waitBlast(z2.who2(), z2.whenName()) || lightning(z2) && now2 - z2.whenName() >= 3L;
    }

    private void thunder(BoryaEntity who, Ears.Sound sound, boolean blast, boolean witnessed) {
        long now2 = ErrandWorld.time(who);
        this.kind = blast ? Lines.BLAST : Lines.LIGHTNING;
        this.where = sound.where();
        Set<String> exists = this.situation(who, !blast);
        boolean wait = witnessed && creeper(sound.who2()) && who.enemy().remembers(ErrandWorld.id(sound.who2()));
        this.whySo = (Lines.BLAST.equals(kind) ? "рядом взорвалось" : "рядом ударила молния")
            + (wait ? ", крипер, которого видел" : "")
            + (exists.contains("рядом") ? ", совсем близко" : "")
            + (exists.contains("видел") ? ", прямо перед глазами" : "");
        Lines.Phrase phrase = null;
        if (!wait && who.said().may(kind, now2)) {
            phrase = Lines.aboutIt(kind, who, who.met(), IdleWorld.random(who), exists);
            if (phrase.empty()) {
                phrase = null;
            }
        }

        this.flinch(who, phrase);
        if (Lines.LIGHTNING.equals(kind) && nearby(who, sound)) {
            jumpOff(who, sound);
        }

        if (phrase == null) {
            who.diary().write(now2, "вздрогнул", Lines.BLAST.equals(kind) ? "от взрыва" : "от молнии", "", 1, this.name(), this.whySo);
            who.eyes().look2(where, false);
            this.move2 = wait ? Move.CREEPER_DASHED : Move.HOLD_OUT;
            this.wait2 = wait ? 60 : 30;
            McFriend.LOGGER.info("Боря: грохот — {} — вздрогнул молча{}", kind.getPath(), wait ? ", смотрю, где рванул крипер" : "");
        } else {
            who.said().willSay(kind, now2);
            who.met().met(kind);
            who.eyes().look2(where, false);
            if (phrase.actsBrave()) {
                this.phrase = phrase;
                who.eyes().antic(5, 3.0F);
                this.gaze = 5;
                this.move2 = Move.ACTS_BRAVE_LOOK;
                this.wait2 = 60;
            } else {
                this.say2(who, phrase, this.whySo);
            }
        }
    }

    private void flinch(BoryaEntity who, Lines.Phrase phrase) {
        who.eyes().flinch(where, 12);
        who.eyes().antic(5, 1.0F);
        this.gaze = 5;
        boolean owInRemark = phrase != null && !phrase.piece2().isEmpty() && phrase.piece2().get(0).pause() == 0 && "урон".equals(phrase.piece2().get(0).voice());
        if (!owInRemark) {
            Sounds.ow(who);
        }
    }

    private void stillThunder(BoryaEntity who, long now2) {
        Ears.Sound more = who.ears().take2(now2, z2 -> thunder(z2, now2));
        if (more != null) {
            who.eyes().flinch(more.where(), 12);
            Sounds.ow(who);
            if (!who.bubble().say()) {
                who.eyes().antic(5, 1.0F);
                this.gaze = 5;
            }

            if (lightning(more) && nearby(who, more) && this.stands()) {
                jumpOff(who, more);
            }
        }
    }

    private boolean stands() {
        switch (this.move2) {
            case SAY: case ACTS_BRAVE_LOOK: case ACTS_BRAVE_TOWARD_YOU_DAT: case BY_BED:
            case AFTER_BLAST: case AFTER_TOWARD_YOU_DAT: case CREEPER_DASHED: case HOLD_OUT: return true;
            default: return false;
        }
    }

    private Set<String> situation(BoryaEntity who, boolean lightning) {
        Set<String> exists = new HashSet<>();
        if (ErrandWorld.position(who).distanceTo(where) <= 16.0) {
            exists.add("близко");
        }

        if (lightning) {
            if (ErrandWorld.position(who).distanceTo(where) <= 6.0) {
                exists.add("рядом");
            }

            if (Sights.sawPoint(who, where)) {
                exists.add("видел");
            }
        }

        if (byRiver(who)) {
            exists.add("у реки");
        }

        findBed(who);
        exists.add(this.bed != null ? "есть кровать" : "нет кровати");
        if (ErrandWorld.server(who)) {
            exists.add(underRoof(who) ? "под крышей" : "не под крышей");
        }

        if (lightning) {
            this.sheltered2 = shelter(who).point;
            if (this.sheltered2 != null) {
                exists.add("есть укрытие");
            }
        }

        return exists;
    }

    private void say2(BoryaEntity who, Lines.Phrase phrase, String whySo) {
        long now2 = ErrandWorld.time(who);
        this.phrase = phrase;
        this.piece3 = -1;
        this.say = 0;
        this.onPrepYouDat = false;
        this.move2 = Move.SAY;
        who.bubble().say2(phrase, this);
        this.faceSkinOnPrepAll(who, phrase, 0);
        who.diary().write(now2, phrase.youDat() ? "сказал игроку" : "сказал про грохот", "«" + phrase.text() + "»", "", 1, this.name(), whySo);
        McFriend.LOGGER.info("Боря: грохот — «{}» ({})", phrase.text(), whySo);
    }

    private void finishedSaying(BoryaEntity who, boolean hidden, String whySo) {
        what = hidden ? Lines.HID2 : Lines.BED;
        long now2 = ErrandWorld.time(who);
        Lines.Phrase phrase = Lines.aboutIt(what, who, who.met(), IdleWorld.random(who));
        if (phrase.empty()) {
            this.move2 = Move.HOLD_OUT;
            this.wait2 = 30;
        } else {
            who.said().willSay(what, now2);
            who.met().met(what);
            this.say2(who, phrase, whySo);
            this.phrase = new Lines.Phrase(phrase.piece2(), phrase.gaze(), phrase.voice());
        }
    }

    private void say(BoryaEntity who) {
        this.say++;
        this.faceSkinAlongPiece(who);
        if (!this.onPrepYouDat && this.phrase.youDat() && this.setFire == null && this.say >= 12 && (who.eyes().onPrepGoals() || this.say >= 40)) {
            viewer = player(who);
            if (viewer != null) {
                who.eyes().look2(viewer);
            }

            this.onPrepYouDat = true;
        }

        if (!who.bubble().say()) {
            if (this.phrase.hid()) {
                this.hid(who);
            } else if (this.phrase.underBed() && this.bed != null) {
                this.towardBed(who);
            } else {
                this.move2 = Move.HOLD_OUT;
                this.wait2 = 30;
            }
        }
    }

    private void faceSkinAlongPiece(BoryaEntity who) {
        int now2 = who.bubble().whose() == this ? who.bubble().piece3() : -1;
        if (this.phrase != null && now2 >= 0 && now2 != this.piece3) {
            this.piece3 = now2;
            if (now2 < this.phrase.piece2().size() && this.phrase.piece2().get(now2).blink2()) {
                who.eyes().blinkNow();
            }

            if (this.phrase.gazePiece(now2) != this.gaze) {
                this.faceSkinOnPrepAll(who, this.phrase, now2);
            }
        }
    }

    private void faceSkinOnPrepAll(BoryaEntity who, Lines.Phrase phrase, int with) {
        int faceSkin = phrase.gazePiece(with);
        if (faceSkin == 0) {
            this.gaze = faceSkin;
        } else {
            if (who.eyes().anticNow() == faceSkin) {
                who.eyes().extend(faceSkin, phrase.hold(with));
            } else {
                who.eyes().antic(faceSkin, phrase.hold(with));
            }

            this.gaze = faceSkin;
        }
    }

    private void hid(BoryaEntity who) {
        target = shelter(who).point;
        if (target == null) {
            target = this.sheltered2;
        }

        this.move2 = Move.HID_RUN;
        this.wait2 = 120;
        if (target == null) {
            this.trip = -1;
        } else {
            who.withoutShovel(true);
            who.runsAway(true);
            who.eyes().release2();
            ErrandWorld.send(who, target);
            this.trip = who.trip();
        }
    }

    private void towardBed(BoryaEntity who) {
        this.move2 = Move.TOWARD_BED;
        this.wait2 = 120;
        target = bedTarget(who);
        if (target == null) {
            this.trip = -1;
        } else {
            who.runsAway(true);
            ErrandWorld.send(who, target);
            this.trip = who.trip();
        }
    }

    private boolean urgentFuse(BoryaEntity who) {
        return fuseTicks(tnt) <= 40 || tnt.distanceTo(who) <= 5.0;
    }

    private boolean interceptFuse(BoryaEntity who, long now2) {
        Ears.Sound hisses = who.ears().take2(now2, z2 -> ourFuse(who, z2) != null);
        candidate = hisses != null ? ourFuse(who, hisses) : findFuse(who);
        if (candidate == null) {
            return false;
        }

        if (this.go2(who)) {
            who.stop();
        }
        this.became(who);
        this.placedTntBlock = null;
        this.placedCart = null;
        this.tnt = candidate;
        this.setFire = owner(candidate, hisses != null ? hisses.who2() : null);
        this.fuse(who);
        return true;
    }

    private void noticePlacedTnt(BoryaEntity who, Ears.Sound sound) {
        recordPlacement(sound);
        this.kind = Lines.TNT_PLACED;
        who.eyes().look2(this.where, false);
        who.eyes().antic(8, 2.0F);
        this.gaze = 8;
        if (Sights.sawPoint(who, this.where)) {
            this.sawPlacedTnt(who);
        } else {
            this.move2 = Move.HEAR_PLACED_TNT;
            this.wait2 = HEAR_TNT;
            McFriend.LOGGER.info("Боря: грохот — рядом поставили динамит, оборачиваюсь");
        }
    }

    private void sawPlacedTnt(BoryaEntity who) {
        if (!this.placedTntExists(who)) {
            this.move2 = Move.HOLD_OUT;
            this.wait2 = 15;
            return;
        }

        long now2 = ErrandWorld.time(who);
        this.whySo = this.setFire != null ? "игрок поставил динамит рядом со мной" : "рядом поставили динамит";
        who.eyes().flinch(this.where, 8);
        who.eyes().antic(15, 3.0F);
        this.gaze = 15;
        who.diary().write(now2, "заметил динамит", "рядом поставили динамит", "", 1, this.name(), this.whySo);
        if (who.said().may(Lines.TNT_PLACED, now2)) {
            Lines.Phrase phrase = Lines.aboutIt(Lines.TNT_PLACED, who, who.met(), IdleWorld.random(who));
            if (!phrase.empty()) {
                who.said().willSay(Lines.TNT_PLACED, now2);
                who.met().met(Lines.TNT_PLACED);
                this.phrase = phrase;
                this.piece3 = -1;
                this.say = 0;
                this.onPrepYouDat = false;
                who.bubble().say2(phrase, this);
                this.faceSkinOnPrepAll(who, phrase, 0);
                who.diary().write(now2, phrase.youDat() ? "сказал игроку" : "сказал про грохот", "«" + phrase.text() + "»", "", 1, this.name(), this.whySo);
                McFriend.LOGGER.info("Боря: грохот — поставили динамит! «{}»", phrase.text());
            }
        } else {
            Sounds.voice(who, "ворчит");
        }

        if (ErrandWorld.position(who).distanceTo(this.where) <= PLACEMENT_RETREAT) {
            this.away(who, 5.0, 8.0);
            if (target != null) {
                who.runsAway(true);
                ErrandWorld.send(who, target);
                this.trip = who.trip();
                this.move2 = Move.RETREAT_FROM_TNT;
                this.wait2 = 60;
                return;
            }
        }

        this.move2 = Move.WATCH_PLACED_TNT;
        this.wait2 = 50;
    }

    private void fuse(BoryaEntity who) {
        this.where = ErrandWorld.position(tnt);
        this.kind = Lines.FUSE;
        if (this.saw2(who) || urgentFuse(who)) {
            this.noticed(who);
        } else {
            who.eyes().flinch(this.where, HEAR_FUSE);
            who.eyes().look2(this.where, false);
            who.eyes().antic(8, 2.5F);
            this.gaze = 8;
            this.move2 = Move.FUSE_LISTEN;
            this.wait2 = HEAR_FUSE;
            McFriend.LOGGER.info("Боря: грохот — шипит за спиной, поворачиваюсь");
        }
    }

    private boolean saw2(BoryaEntity who) {
        return this.tnt != null && this.tnt.isAlive() && Sights.sawParts(who, this.tnt);
    }

    private void noticed(BoryaEntity who) {
        who.eyes().look2(this.where, false);
        this.move2 = Move.FUSE_NOTICED;
        this.noticedIn = ErrandWorld.time(who);
    }

    private void bySaw(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        this.whySo = this.setFire != null ? "игрок поджёг динамит рядом со мной" : "рядом зашипел динамит";
        Sounds.ow(who);
        who.eyes().flinch(this.where, 6);
        who.eyes().antic(5, 2.0F);
        this.gaze = 5;
        who.diary().write(now2, this.setFire != null ? "игрок поджёг динамит" : "заметил динамит", "увидел горящий динамит и убежал", "", 1, this.name(), this.whySo);
        if (who.said().may(Lines.FUSE, now2)) {
            Lines.Phrase scream = Lines.aboutIt(Lines.FUSE, who, who.met(), IdleWorld.random(who));
            if (!scream.empty()) {
                who.said().willSay(Lines.FUSE, now2);
                who.met().met(Lines.FUSE);
                who.bubble().say2(scream, this);
                this.faceSkinOnPrepAll(who, scream, 0);
                who.diary().write(now2, scream.youDat() ? "сказал игроку" : "сказал про грохот", "«" + scream.text() + "»", "", 1, this.name(), this.whySo);
                McFriend.LOGGER.info("Боря: грохот — динамит! «{}»", scream.text());
            }
        }

        this.away(who);
        this.wait2 = 120;
        if (target == null) {
            McFriend.LOGGER.info("Боря: грохот — бежать от динамита некуда");
            this.move2 = Move.FUSE_WAIT;
        } else {
            who.withoutShovel(true);
            who.runsAway(true);
            who.eyes().release2();
            ErrandWorld.send(who, target);
            this.trip = who.trip();
            this.move2 = Move.FUSE_RUN;
        }
    }

    private void away(BoryaEntity who) {
        this.away(who, 15.0, 20.0);
        if (target == null) this.away(who, 9.0, 13.0);
        if (target == null) this.away(who, 5.0, 8.5);
    }

    private void away(BoryaEntity who, double offFromTnt, double toTnt) {
        Spots.Columns columns = Spots.of(ErrandWorld.level(who));
        double awayX = who.getX() - this.where.x;
        double awayZ = who.getZ() - this.where.z;
        double away = Math.hypot(awayX, awayZ) < 0.01 ? IdleWorld.random(who).nextDouble() * Math.PI * 2.0 : Math.atan2(awayZ, awayX);
        target = null;
        double better = 0.0;

        for (int attempt = 0; attempt < 24; attempt++) {
            double corner2 = away + (IdleWorld.random(who).nextDouble() - 0.5) * Math.PI;
            double far = offFromTnt + IdleWorld.random(who).nextDouble() * (toTnt - offFromTnt);
            int x = (int)Math.floor(this.where.x + Math.cos(corner2) * far);
            int z = (int)Math.floor(this.where.z + Math.sin(corner2) * far);
            if (columns.loaded(x, z)) {
                cell = Spots.ground(ErrandWorld.level(who), x, z, ErrandWorld.block(who).getY(), 3, 3, ErrandWorld.height(who));
                if (cell != null) {
                    double fromThere = ErrandWorld.bottom(cell).distanceTo(this.where);
                    if (fromThere >= offFromTnt) {
                        double path = ErrandWorld.center(cell).distanceTo(ErrandWorld.position(who));
                        if (target == null || path < better) {
                            target = cell;
                            better = path;
                        }
                    }
                }
            }
        }

    }

    private boolean bang(BoryaEntity who, long now2) {
        Ears.Sound bang = who.ears().take2(now2, z2 -> explosion(z2) && (z2.where().distanceTo(this.where) < 5.0 || z2.who2() == this.tnt));
        if (bang == null) {
            return false;
        }

        if (this.move2 != Move.FUSE_LISTEN && this.move2 != Move.FUSE_BEHIND_WALL && this.move2 != Move.FUSE_NOTICED) {
            if (this.go2(who)) {
                who.stop();
            }

            this.became(who);
            Sounds.ow(who);
            who.eyes().flinch(bang.where(), 12);
            who.eyes().antic(5, 1.0F);
            who.eyes().look2(bang.where(), false);
            this.gaze = 5;
            this.where = bang.where();
            this.move2 = Move.AFTER_BLAST;
            this.wait2 = 30;
            return true;
        } else {
            this.tnt = null;
            this.setFire = null;
            this.thunder(who, bang, true, false);
            return true;
        }
    }

    private void after(BoryaEntity who, long now2) {
        what = this.setFire != null ? Lines.AFTER_FUSE : Lines.BLAST;
        String why = this.setFire != null ? "игрок поджёг динамит рядом со мной" : "рядом взорвался динамит";
        if (!who.said().may(what, now2)) {
            this.pinch(who);
        } else {
            Lines.Phrase phrase = Lines.aboutIt(what, who, who.met(), IdleWorld.random(who), this.setFire != null ? Set.of() : this.situation(who, false));
            if (phrase.empty()) {
                this.pinch(who);
            } else {
                who.said().willSay(what, now2);
                who.met().met(what);
                this.say2(who, phrase, why);
            }
        }
    }

    private void pinch(BoryaEntity who) {
        who.eyes().antic(3, 2.0F);
        this.gaze = 3;
        Sounds.voice(who, "злой");
        this.move2 = Move.HOLD_OUT;
        this.wait2 = 40;
        McFriend.LOGGER.info("Боря: грохот — молча щурится на тебя");
    }

    private boolean go2(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private void became(BoryaEntity who) {
        this.trip = -1;
        who.runsAway(false);
        who.withoutShovel(false);
    }

    public String move2() {
        return this.move2.name();
    }

    public Lines.Phrase phrase() {
        return this.phrase;
    }

    private enum Move {
        SAY("говорит"),
        ACTS_BRAVE_LOOK("смотрит на место взрыва"),
        ACTS_BRAVE_TOWARD_YOU_DAT("храбрится"),
        HID_RUN("бежит прятаться"),
        HID_SID("прячется"),
        HID_FOUND("его нашли — смотрит на тебя"),
        TOWARD_BED("бежит к кровати"),
        BY_BED("смотрит на кровать"),
        FUSE_LISTEN("слышит шипение"),
        FUSE_BEHIND_WALL("смотрит, что шипит"),
        FUSE_NOTICED("заметил динамит"),
        FUSE_RUN("бежит от динамита"),
        FUSE_WAIT("ждёт взрыва"),
        HEAR_PLACED_TNT("смотрит на динамит"),
        RETREAT_FROM_TNT("отходит от динамита"),
        WATCH_PLACED_TNT("пялится на динамит"),
        AFTER_BLAST("смотрит на место взрыва"),
        AFTER_TOWARD_YOU_DAT("поворачивается к тебе"),
        CREEPER_DASHED("смотрит, где рванул крипер"),
        HOLD_OUT("стоит"),
        READY("");

        final String word;

        Move(String word) {
            this.word = word;
        }
    }

    static boolean dangerousNearby(BoryaEntity who) {
        Enemies enemy = who.enemy();
        ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
        owner.player = who.nearbyOwner(16.0);
        return enemy.aim(who) != null || owner.player != null && enemy.angryBy(owner.player);
    }

    static void flinchBorya(BoryaEntity who, Ears.Sound sound) {
        who.eyes().flinch(sound.where(), FLINCH);
        who.eyes().antic(5, 1.0F);
        Sounds.ow(who);
        who.diary().write(ErrandWorld.time(who), "вздрогнул", "от взрыва", "", 1, "враг атакует", "рядом взорвалось, в бою");
    }

    private static boolean nearby(BoryaEntity who, Ears.Sound sound) {
        return ErrandWorld.position(who).distanceTo(sound.where()) <= 16.0;
    }

    private static void jumpOff(BoryaEntity who, Ears.Sound sound) {
        if (!standing(who) || ErrandWorld.wet(who) || who.isInLava()) return;
        double dx = who.getX() - sound.where().x;
        double dz = who.getZ() - sound.where().z;
        double length = Math.hypot(dx, dz);
        if (length < 0.01) {
            dx = -gaze(who).x;
            dz = -gaze(who).z;
            length = Math.max(0.01, Math.hypot(dx, dz));
        }
        dx /= length;
        dz /= length;
        int x = (int)Math.floor(who.getX() + dx * JUMP_FAR);
        int z = (int)Math.floor(who.getZ() + dz * JUMP_FAR);
        if (ground(who, x, z, 1) == null) {
            McFriend.LOGGER.info("Боря: грохот — отпрыгнуть некуда");
        } else {
            jump(who, dx * JUMP_AWAY, JUMP_UP, dz * JUMP_AWAY);
        }
    }

    private static boolean byRiver(BoryaEntity who) {
        River river = new River(who);
        int x = ErrandWorld.block(who).getX();
        int z = ErrandWorld.block(who).getZ();
        for (int dx = -RIVER_FAR; dx <= RIVER_FAR; dx += 2) {
            for (int dz = -RIVER_FAR; dz <= RIVER_FAR; dz += 2) {
                if (river.water(x + dx, z + dz)) return true;
            }
        }
        return false;
    }

    private void findBed(BoryaEntity who) {
        bed = null;
        around(ErrandWorld.block(who), BED_FAR, 3).forEach(pos -> {
            if (!bedBlock(who, pos)) return;
            if (bed == null || ErrandWorld.distanceSquared(pos, ErrandWorld.block(who))
                    < ErrandWorld.distanceSquared(bed, ErrandWorld.block(who))) {
                bed = fixed(pos);
            }
        });
    }

    private static Refuge shelter(BoryaEntity who) {
        Refuge result = new Refuge(who);
        if (result.owner == null) return result;
        double away = Math.atan2(who.getZ() - result.owner.getZ(), who.getX() - result.owner.getX());
        for (int radius = 2; radius <= 10; radius++) {
            for (int step = 0; step < 24; step++) {
                double angle = away + Math.toRadians(15.0 * ((step + 1) / 2) * (step % 2 == 0 ? 1 : -1));
                int x = (int)Math.floor(who.getX() + Math.cos(angle) * radius);
                int z = (int)Math.floor(who.getZ() + Math.sin(angle) * radius);
                if (!result.columns.loaded(x, z)) continue;
                result.point = ground(who, x, z, 3);
                if (result.point == null) continue;
                if (!Sights.sawFromThere(who, result.point, result.owner) && !underRain(who, result.point)) return result;
                result.point = null;
            }
        }
        return result;
    }

    static <E> E selectFuse(Iterable<E> candidates, java.util.function.Predicate<E> preferred,
                            java.util.function.ToDoubleFunction<E> squaredDistance) {
        E best = null;
        double nearest = Double.MAX_VALUE;
        for (E candidate : candidates) {
            if (preferred.test(candidate)) return candidate;
            double distance = squaredDistance.applyAsDouble(candidate);
            if (distance < nearest) {
                best = candidate;
                nearest = distance;
            }
        }
        return best;
    }

    static <P, D> P besideBed(Iterable<D> directions, java.util.function.Function<D,P> ground) {
        for (D side : directions) {
            P target = ground.apply(side);
            if (target != null) return target;
        }
        return null;
    }

    static boolean placement(double distance, boolean cart, java.util.function.BooleanSupplier unlit,
                             boolean block, java.util.function.BooleanSupplier tnt) {
        if (distance > PLACEMENT_RANGE) return false;
        return cart ? unlit.getAsBoolean() : block && tnt.getAsBoolean();
    }
}
