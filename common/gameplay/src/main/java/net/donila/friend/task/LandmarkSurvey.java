package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Met;
import net.donila.friend.talk.Remark;

/** Cave observations and reactions shared by all supported worlds. */
public abstract class LandmarkSurvey<W,P,V> {
    enum Site { CITY, STRONGHOLD, HALL, MINESHAFT, PORTAL }
    abstract W world(BoryaEntity who);
    abstract P pos(BoryaEntity who);
    abstract long pack(P pos);
    abstract V center(P pos);
    abstract V railPoint(P pos);
    abstract V playerPosition(BoryaEntity who);
    abstract double distance(V from, V to);
    abstract double goalDistance(BoryaEntity who);
    abstract void look(BoryaEntity who, V point);
    abstract void follow(BoryaEntity who, V a, V b, double fraction);
    abstract Long site(W level, P point, Site site);
    abstract boolean inside(long site, BoryaEntity who);
    abstract void noteDownEntrance(W level, BoryaEntity who);
    abstract void forgetsFar(BoryaEntity who);
    abstract LandmarkView<P> inspects(W level, BoryaEntity who);
    abstract List<P> visible(W level, BoryaEntity who, List<P> cells, int limit);
    abstract P dungeonClean(W level, BoryaEntity who);
    abstract Underground.Meeting cartMeeting(W level, BoryaEntity who);
    abstract P bottomOfCanyon(W level, BoryaEntity who);
    abstract String spawnerType(W level, P pos);
    abstract String library(W level, BoryaEntity who);
    abstract P nearbyLava(W level, BoryaEntity who);
    abstract V midpoint(List<P> cells);
    abstract P climb(W level, BoryaEntity who);
    abstract List<V> lineRails(W level, BoryaEntity who);
    abstract boolean web(BoryaEntity who);
    abstract void trialAndStores(W level, BoryaEntity who);

    private final LandmarkView<P> empty = LandmarkView.empty();
    LandmarkView<P> overview = empty;
    final Set<String> said = new HashSet<>();
    final Map<Long, String> spawner = new HashMap<>();
    final Set<Long> dungeon = new HashSet<>();
    boolean geodeSaw;
    long spiderIn = -4611686018427387904L;
    long lavaIn = -4611686018427387904L;
    final Map<Long, P> entered = new HashMap<>();
    boolean darkness;
    boolean crouch;
    boolean existsMet;
    V youWas;
    long youStandsWith;
    List<V> line;
    double alongLine;
    long wardenIn = -4611686018427387904L;

    public boolean existsMet() {
        return this.existsMet;
    }

    public boolean darkness() {
        return this.darkness;
    }

    public boolean crouch() {
        return this.crouch;
    }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) {
            W world3 = world(who);
            long now = MinePort.now(who);
            if (ErrandWorld.age(who) % 10 == 0) {
                boolean was = this.darkness;
                this.darkness = Buildings.inDarkness(who);
                if (was != this.darkness) {
                    who.applyDefaultSpeed();
                    McFriend.LOGGER.info("Боря: {}", this.darkness ? "вошёл в глубокую тьму" : "вышел из глубокой тьмы");
                }

                this.trackBehindByYou(who, now);
                this.noteDownEntrance(world3, who);
            }

            if (this.darkness) {
                who.eyes().fight(16);
                this.crouch = who.goalsMove() != null && goalDistance(who) <= 6.0;
            } else {
                this.crouch = false;
            }

            this.leadAlongRails(who);
            if (ErrandWorld.age(who) % 10 == 0) {
                this.spider(who, now);
                this.trialAndStores(world3, who);
                this.torch(world3, who);
            }

            if (ErrandWorld.age(who) % 20 == 0) {
                if (Cramped.underGround(MinePort.server(who), ErrandWorld.block(who)) && Underground.you(who) != null) {
                    this.overview = this.inspects(world3, who);
                    this.forgetsFar(who);
                    this.existsMet = this.met(world3, who) != null;
                    if (Underground.free(who) && !who.bubble().say()) {
                        this.sayWhatSaw(world3, who, now);
                    }
                } else {
                    this.overview = empty;
                    this.existsMet = false;
                }
            }
        }
    }

    private void trackBehindByYou(BoryaEntity who, long now2) {
        V you = playerPosition(who);
        if (you == null) {
            this.youWas = null;
        } else {
            if (this.youWas == null || distance(you, youWas) > 0.3) {
                this.youWas = you;
                this.youStandsWith = now2;
            }
        }
    }

    public boolean youStands(BoryaEntity who) {
        return this.youWas != null && MinePort.now(who) - this.youStandsWith >= 60L;
    }

    Underground.Meeting met(W world3, BoryaEntity who) {
        P feet = pos(who);
        Met met = who.met();
        Long city = site(world3, feet, Site.CITY);
        if (city != null && met.met2(Lines.MINE_CITY) == 0 && this.inside(city, who)) {
            return Buildings.first(Lines.MINE_CITY);
        }

        if (city == null && this.darkness && met.met2(Lines.MINE_DARKNESS) == 0) {
            return Buildings.first(Lines.MINE_DARKNESS);
        }

        Long STRONG = site(world3, feet, Site.STRONGHOLD);
        if (STRONG != null && met.met2(Lines.MINE_STRONG) == 0 && this.inside(STRONG, who)) {
            return Buildings.first(Lines.MINE_STRONG);
        }

        Long hall = site(world3, feet, Site.HALL);
        if (hall != null && met.met2(Lines.MINE_HALL) == 0 && this.inside(hall, who)) {
            return Buildings.first(Lines.MINE_HALL);
        }

        Long mine = site(world3, feet, Site.MINESHAFT);
        if (mine != null && met.met2(Lines.MINE_ABANDONED) == 0 && !this.goals(world3, who, Lines.MINE_ABANDONED).isEmpty()) {
            return Buildings.first(Lines.MINE_ABANDONED);
        }

        if (met.met2(Lines.MINE_DUNGEON) == 0 && this.dungeonClean(world3, who) != null) {
            return Buildings.first(Lines.MINE_DUNGEON);
        }

        if (!this.geodeSaw
            && met.met2(Lines.MINE_GEODE) == 0
            && Buildings.inGeode(MinePort.server(who), who)
            && visible(world3, who, inPlace(this.overview.crystal2(), this.overview.amethyst()), 4).size() >= 4) {
            return new Underground.Meeting(Underground.Manner.FIRST, Lines.MINE_GEODE, "общее", null, Collections.singleton("первый взгляд"), Collections.singleton("первый взгляд"));
        }

        if (met.met2(Lines.MINE_BONES) == 0 && visible(world3, who, this.overview.bones(), 2).size() >= 2) {
            return Buildings.first(Lines.MINE_BONES);
        }

        if (met.met2(Lines.MINE_CANYON) == 0 && bottomOfCanyon(world3, who) != null) {
            return Buildings.first(Lines.MINE_CANYON);
        }

        if (met.met2(Lines.MINE_HUGE) == 0 && city == null && !this.darkness && STRONG == null && hall == null && Buildings.huge(MinePort.server(who), who)) {
            return Buildings.first(Lines.MINE_HUGE);
        }

        return cartMeeting(world3, who);
    }

    private List<P> inPlace(List<P> a, List<P> b) {
        List<P> all = new ArrayList<>(a);
        all.addAll(b);
        return all;
    }

    boolean counted(BoryaEntity who, Object kind) {
        if (Lines.MINE_GEODE.equals(kind)) {
            this.geodeSaw = true;
            return true;
        }

        if (Lines.MINE_CITY.equals(kind)) {
            who.met().met(Lines.MINE_DARKNESS);
        }

        return false;
    }

    List<V> goals(W world3, BoryaEntity who, Object kind) {
        List<P> what;
        if (Lines.MINE_ABANDONED.equals(kind)) {
            List<P> r2 = visible(world3, who, this.overview.rails(), 2);
            List<P> p = visible(world3, who, this.overview.props(), 2);
            List<P> in = visible(world3, who, this.overview.spider(), 2);
            what = new ArrayList<>();

            for (int i = 0; i < 2; i++) {
                for (List<P> from : Arrays.asList(r2, p, in)) {
                    if (i < from.size()) {
                        what.add(from.get(i));
                    }
                }
            }
        } else if (Lines.MINE_GEODE.equals(kind)) {
            what = visible(world3, who, inPlace(this.overview.crystal2(), this.overview.amethyst()), 4);
        } else if (Lines.MINE_BONES.equals(kind)) {
            what = visible(world3, who, this.overview.bones(), 4);
        } else if (Lines.MINE_DUNGEON.equals(kind)) {
            what = visible(world3, who, this.overview.moss(), 4);
        } else if (Lines.MINE_HALL.equals(kind)) {
            what = visible(world3, who, inPlace(this.overview.hall(), this.overview.trial()), 4);
        } else {
            if (!Lines.MINE_CITY.equals(kind) && !Lines.MINE_DARKNESS.equals(kind)) {
                if (Lines.MINE_CANYON.equals(kind)) {
                    P bottom = bottomOfCanyon(world3, who);
                    return bottom == null ? Collections.emptyList() : Collections.singletonList(center(bottom));
                }

                return Collections.emptyList();
            }

            what = visible(world3, who, inPlace(this.overview.rockShort(), this.overview.screamer()), 4);
        }

        List<V> point2 = new ArrayList<>();

        for (P r2 : what) {
            point2.add(center(r2));
        }

        return Collections.unmodifiableList(point2);
    }

    List<V> rails(W world3, BoryaEntity who) {
        List<V> point2 = new ArrayList<>();

        for (P r2 : visible(world3, who, this.overview.rails(), 3)) {
            point2.add(railPoint(r2));
        }

        return point2;
    }

    private void sayWhatSaw(W world3, BoryaEntity who, long now2) {
        for (P where : visible(world3, who, this.overview.spawner(), 3)) {
            String whose = spawnerType(world3, where);
            this.spawner.putIfAbsent(pack(where), whose == null ? "" : whose);
            if (dungeon2(whose)
                && site(world3, where, Site.MINESHAFT) == null
                && site(world3, where, Site.STRONGHOLD) == null
                && site(world3, where, Site.HALL) == null) {
                this.dungeon.add(pack(where));
            }

            if (this.said.add("s:" + pack(where)) && this.aboutItSpawner(who, where, whose)) {
                return;
            }
        }

        Long mine = site(world3, pos(who), Site.MINESHAFT);
        if (mine != null && who.met().met2(Lines.MINE_ABANDONED) > 0 && !this.said.contains("r:" + mine)) {
            List<V> line = this.lineRails(world3, who);
            if (line.size() >= 4) {
                this.line = line;
                this.alongLine = 0.0;
                look(who, line.get(0));
                if (Remark.say2(who, Lines.MINE_RAILS, this)) {
                    this.said.add("r:" + mine);
                    McFriend.LOGGER
                        .info("Боря: рельсы — гляжу вдоль, {} точек, от {}", line.size(), line.get(0));
                    return;
                }

                this.line = null;
            }
        }

        String library = library(world3, who);
        if (library != null && !said.contains(library)) {
            List<P> shelves = visible(world3, who, overview.shelf(), 5);
            if (shelves.size() >= 5) {
                look(who, center(shelves.get(0)));
                if (Remark.say2(who, Lines.MINE_LIBRARY, this)) {
                    said.add(library);
                    return;
                }
            }
        }

        List<P> frameBox = visible(world3, who, this.overview.frameBox(), 12);
        if (frameBox.size() >= 2) {
            P first = frameBox.get(0);
            Long her = site(world3, first, Site.STRONGHOLD);
            String key = "f:" + (her != null ? her : pack(first));
            if (!this.said.contains(key)) {
                look(who, midpoint(frameBox));
                if (Remark.say2(who, Lines.MINE_FRAME_BOX, this)) {
                    this.said.add(key);
                    return;
                }
            }
        }

        if (who.met().met2(Lines.MINE_SCREAMER) == 0) {
            List<P> SCREAMER = visible(world3, who, this.overview.screamer(), 1);
            if (!SCREAMER.isEmpty()) {
                look(who, center(SCREAMER.get(0)));
                if (Remark.say2(who, Lines.MINE_SCREAMER, this)) {
                    who.met().met(Lines.MINE_SCREAMER);
                    return;
                }
            }
        }

        for (P stone2 : visible(world3, who, this.overview.obsidian(), 3)) {
            Long portal = site(world3, stone2, Site.PORTAL);
            if (portal != null && !this.said.contains("p:" + portal)) {
                look(who, center(stone2));
                if (Remark.say2(who, Lines.MINE_RUINED_PORTAL, this)) {
                    this.said.add("p:" + portal);
                    return;
                }
            }
        }

        if (now2 - this.lavaIn >= 3600L) {
            P lava = nearbyLava(world3, who);
            if (lava != null) {
                look(who, center(lava));
                if (Remark.say2(who, Lines.MINE_CANYON_LAVA, this)) {
                    this.lavaIn = now2;
                }
            }
        }
    }

    static boolean dungeon2(String whose) {
        return "minecraft:zombie".equals(whose) || "minecraft:skeleton".equals(whose) || "minecraft:spider".equals(whose);
    }

    private boolean aboutItSpawner(BoryaEntity who, P where, String whose) {
        String var10000;
        if (whose == null) {
            var10000 = null;
        } else {
            switch (whose) {
                case "minecraft:zombie":
                    var10000 = "зомби";
                    break;
                case "minecraft:skeleton":
                    var10000 = "скелет";
                    break;
                case "minecraft:spider":
                    var10000 = "паук";
                    break;
                default:
                    var10000 = null;
            }
        }

        String mark = var10000;
        look(who, center(where));
        boolean willSay = "minecraft:cave_spider".equals(whose)
            ? Remark.say2(who, Lines.MINE_SPAWNER_SPIDER, this)
            : mark != null && Remark.say2(who, Lines.MINE_SPAWNER, this, Collections.singleton(mark), Collections.singleton(mark));
        McFriend.LOGGER.info("Боря: спавнер {} ({}) — {}", new Object[]{where, whose, willSay ? "сказал" : "фраз нет, молчу"});
        return willSay;
    }

    private void torch(W world3, BoryaEntity who) {
        if (who.met().met2(Lines.MINE_TORCH) <= 0 && Underground.you(who) != null) {
            P climb = this.climb(world3, who);
            if (climb != null) {
                look(who, center(climb));
                if (Remark.say2(who, Lines.MINE_TORCH, this)) {
                    who.met().met(Lines.MINE_TORCH);
                    McFriend.LOGGER.info("Боря: из спавнера {} лезут — про факел", climb);
                }
            }
        }
    }

    private void leadAlongRails(BoryaEntity who) {
        if (this.line != null) {
            if (!who.bubble().my(this) && who.bubble().whose() != this) {
                this.line = null;
            } else if (who.bubble().whose() == this) {
                this.alongLine += 0.125;
                int n = this.line.size();
                double circle = (n - 1) * 2.0;
                double tr = this.alongLine % circle;
                double where = tr <= n - 1 ? tr : circle - tr;
                int i = (int)Math.floor(where);
                V a = this.line.get(Math.min(i, n - 1));
                V b = this.line.get(Math.min(i + 1, n - 1));
                follow(who, a, b, where - i);
            }
        }
    }

    private void spider(BoryaEntity who, long now2) {
        if (now2 - this.spiderIn >= 2400L && Underground.you(who) != null) {
            if (web(who)) {
                if (Remark.say2(who, Lines.MINE_SPIDER, this)) {
                    this.spiderIn = now2;
                    McFriend.LOGGER.info("Боря: застрял в паутине");
                }
            }
        }
    }

    public abstract boolean youByGeode(BoryaEntity who);

    public boolean play(BoryaEntity who) {
        return who.met().met2(Lines.MINE_GEODE) > 0
            && this.youByGeode(who)
            && !this.overview.crystal2().isEmpty()
            && ErrandWorld.server(who)
            && !visible(world(who), who, this.overview.crystal2(), 1).isEmpty();
    }

    public List<P> crystal2(BoryaEntity who) {
        return ErrandWorld.server(who) ? visible(world(who), who, this.overview.crystal2(), 6) : Collections.emptyList();
    }

    public List<P> amethyst() {
        return this.overview.amethyst();
    }

    void spawnerBroke(BoryaEntity who, P where, String whose) {
        this.spawner.remove(pack(where));
        if (ErrandWorld.server(who) && dungeon2(whose)
            && site(world(who), where, Site.MINESHAFT) == null
            && site(world(who), where, Site.STRONGHOLD) == null) {
            this.dungeon.add(pack(where));
        }

        if (Underground.you(who) != null && Remark.say2(who, Lines.MINE_SPAWNER_BROKE, this)) {
            McFriend.LOGGER.info("Боря: ты сломал спавнер {} ({}) — рад", where, whose);
        }
    }

    void silverfish(BoryaEntity who) {
        if (who.met().met2(Lines.MINE_SILVERFISH) == 0 && Underground.you(who) != null && Remark.say2(who, Lines.MINE_SILVERFISH, this)) {
            who.met().met(Lines.MINE_SILVERFISH);
            McFriend.LOGGER.info("Боря: чешуйница из камня в крепости");
        }
    }

    void portal(BoryaEntity who, boolean edge, P where) {
        if (Underground.you(who) != null) {
            look(who, center(where));
            boolean home = who.home().home() != null;
            boolean willSay = edge
                ? Remark.say2(who, Lines.MINE_PORTAL_EDGE, this, home ? Collections.singleton("дом") : Collections.emptySet())
                : Remark.say2(who, Lines.MINE_PORTAL_HELL, this);
            McFriend.LOGGER
                .info("Боря: портал {} открылся у {} — {}", new Object[]{edge ? "в Край" : "в ад", where, willSay ? "сказал" : "не сказал"});
        }
    }

    public void forgets() {
        this.said.clear();
        this.spawner.clear();
        this.dungeon.clear();
        this.geodeSaw = false;
        this.entered.clear();
        this.spiderIn = -4611686018427387904L;
        this.lavaIn = -4611686018427387904L;
        this.wardenIn = -4611686018427387904L;
    }

    public String overviewLines() {
        LandmarkView<P> o = this.overview;
        return "спавнеров "
            + o.spawner().size()
            + ", рельсов "
            + o.rails().size()
            + ", подпорок "
            + o.props().size()
            + ", паутины "
            + o.spider().size()
            + ", полок "
            + o.shelf().size()
            + ", рамок "
            + o.frameBox().size()
            + ", крикунов "
            + o.screamer().size()
            + ", кристаллов "
            + o.crystal2().size()
            + ", аметиста "
            + o.amethyst().size()
            + ", костей "
            + o.bones().size()
            + ", обсидиана "
            + o.obsidian().size()
            + ", скалка "
            + o.rockShort().size()
            + (this.darkness ? ", тьма" : "");
    }

}
