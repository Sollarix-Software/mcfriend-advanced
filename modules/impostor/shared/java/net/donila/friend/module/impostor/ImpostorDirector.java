package net.donila.friend.module.impostor;

import java.util.Random;
import net.donila.friend.platform.Platform;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.FriendshipProgress;
import static net.donila.friend.module.impostor.ImpostorStory.*;

/** One pass per second, under the real companion's WorldSkills scope. */
final class ImpostorDirector {
    final ImpostorStorage storage;
    final ImpostorStory story;
    final ImpostorWorld world;
    private final Random random = new Random();
    private boolean debugRead;

    ImpostorDirector(ImpostorStorage data, ImpostorWorld world) {
        this.storage = data;
        this.story = data.story;
        this.world = world;
    }

    void tick() {
        ImpostorStory s = story;
        if (!debugRead) {
            debugRead = true;
            String jump = System.getProperty("mcfriend.impostor.phase", "");
            if (Platform.get().isDevelopment() && !jump.isEmpty() && s.phase == Phase.WAIT) {
                for (Phase phase : Phase.values()) {
                    if (phase.ordinal() <= Phase.CHOOSE.ordinal() && phase.name().equals(jump)) {
                        begin();
                        s.enter(phase, random);
                        break;
                    }
                }
            }
        }
        if (!s.slept && s.phase == Phase.WAIT && world.sleptAtHome()) {
            s.slept = true;
            storage.changed();
        }
        if (s.phase == Phase.WAIT) {
            long last = s.lastNight;
            if (s.start(BoryaProgress.livedTicks(), world.day(), world.home() && FriendshipProgress.unlocked(), random)) {
                begin();
                world.message("signs");
            }
            if (last != s.lastNight) storage.changed();
            return;
        }
        storage.changed();
        s.clock += 20;
        if (s.phase == Phase.END) {
            if (s.companion()) companion();
            else world.clear();
            if (s.latePage()) world.message("late");
            if (s.ending == Ending.MIRROR) world.sense(s.clock);
            if (s.difficulty == 4 && s.clock % 3600 == 0 && world.dark()) world.noise();
            return;
        }
        if (s.advance(random)) {
            world.clear();
            world.message("stage." + s.phase.ordinal());
        }
        if (s.clock >= s.copyAt) {
            s.skin = world.skin();
            s.scarf = world.scarf();
            s.gesture = world.crouching() ? 1 : 0;
            s.coat = world.who.coat();
            s.copyAt = s.clock + s.copyDelay();
        }
        if (s.phase == Phase.LEARN || s.phase == Phase.REPLACE || s.phase == Phase.CHOOSE) {
            if (!s.originSet) rememberSite(world.spot(12, 24));
            if (s.originSet && !s.found && world.near(s.first, 5)) {
                s.found = true;
                world.message("found");
            }
        }
        if (s.playing != null && s.clock >= s.until) {
            s.playing = null;
            world.clear();
        }
        if (s.phase == Phase.SIGNS) {
            if (s.clock >= s.nextScene) {
                world.noise();
                world.message("sign." + random.nextInt(3));
                s.nextScene = s.clock + s.interval();
            }
            return;
        }
        if (s.phase == Phase.WATCH) {
            if (s.clock >= s.nextScene) {
                long spot = world.spot(30, 60);
                if (spot != ImpostorWorld.NONE) {
                    rememberSite(spot);
                    world.show(s, spot);
                    s.until = s.clock + 300;
                    s.nextScene = s.clock + s.interval();
                    world.message("watch");
                } else s.nextScene = s.clock + 200;
            }
            if (world.present()) {
                world.observe();
                if (s.clock >= s.until || world.tooClose() || (s.until - s.clock < 180 && !world.watched())) world.clear();
            }
            return;
        }
        if (s.phase == Phase.AFTER && s.ending == Ending.ALONE) {
            world.clear();
            world.retreat(s.clock);
            return;
        }
        if (s.clock >= s.nextScene && s.phase != Phase.AFTER && (s.phase != Phase.CHOOSE || s.clues != ALL)) {
            scene();
        }
        if (s.playing != null) {
            if (s.playing != Scene.PAGE && !world.present()) world.play(s, s.playing);
            world.act(s.playing);
        } else if (s.shadow() || s.phase == Phase.CHOOSE) {
            if (!world.present()) world.show(s, world.spot(3, 7));
            world.follow(s.gesture == 1, s.clock);
            if (s.shadow()) world.retreat(s.clock);
            if (s.phase == Phase.CHOOSE && s.clock % 200 == 0) world.gather();
        } else world.clear();
    }

    private void begin() {
        story.original = world.identity();
        story.skin = world.skin();
        story.coat = world.who.coat();
        story.scarf = world.scarf();
        story.gift = world.memory();
        story.recent = story.gift;
        story.copyAt = story.clock + story.copyDelay();
        storage.changed();
    }

    private void rememberSite(long spot) {
        if (spot != ImpostorWorld.NONE && !story.originSet) {
            story.first = spot;
            story.originSet = true;
        }
    }

    private void scene() {
        ImpostorStory s = story;
        int available = world.feasible();
        Scene picked = s.draw(available, random);
        if (picked == null || !world.play(s, picked)) {
            s.nextScene = s.clock + 180;
            return;
        }
        s.witness(picked);
        world.message("scene." + picked.ordinal());
        if (picked == Scene.PAGE) world.note();
        if (s.difficulty == 4 && random.nextBoolean()) world.noise();
    }

    private void companion() {
        ImpostorStory s = story;
        if (s.clock < s.restUntil) return;
        if (world.fallen()) {
            s.health = 0;
            s.restUntil = s.clock + 1200;
            world.clear();
            world.message("rest");
            return;
        }
        if (s.health <= 0) s.health = 10;
        if (!world.present()) world.show(s, s.order == Order.STAY && s.anchored ? s.stay : world.spot(2, 6));
        if (!world.present()) return;
        s.health = world.vitality(s.clock % 200 == 0);
        if (s.order == Order.FOLLOW) world.follow(false, s.clock);
        if (s.order == Order.HOME) world.goHome();
        if (s.order == Order.STAY) world.stay(s.stay);
        if (s.order == Order.GUARD) world.defend(s.bond, s.clock);
        if (world.close() && s.gainTrust()) world.message("bond", s.bond);
        if (world.close() && s.clock % 3600 == 0) world.message("nature." + s.nature, world.translation("name." + s.name));
        if (s.order == Order.FOLLOW && world.close()) {
            if (s.nature == 0 && s.clock % 200 == 0) world.swing();
            if (s.nature == 1 && s.clock % 100 == 0) world.crouch(true);
            if (s.nature == 2 && s.bond >= 3) world.defend(s.bond, s.clock);
        }
    }

    boolean hit(Object player, Object entity) {
        if (story.phase != Phase.CHOOSE || player != world.player) return false;
        int mask = world.target(entity);
        if (mask == 0) return false;
        story.attacks |= mask;
        world.message(story.attacks == 3 ? "both" : "hit");
        storage.changed();
        return true;
    }

    private void finish(Ending ending) {
        ImpostorStory s = story;
        if (!s.choose(ending)) return;
        world.clear();
        world.message("end." + ending.ordinal());
        if (ending == Ending.FRIEND) world.reward();
        if (s.companion()) {
            s.name = Integer.toString(1 + s.nature);
            s.scarf = "cyan";
            s.order = Order.FOLLOW;
        }
        if (s.phase == Phase.END) world.gather();
        storage.changed();
    }

    void action(String id) {
        ImpostorStory s = story;
        if (!world.available(s.companion()) || !s.journal()) return;
        if (!s.companion() && !world.identity().equals(s.original)) return;
        if (id.equals("track") && s.shadow()) s.tracking = !s.tracking;
        else if (id.equals("meet") && s.phase == Phase.AFTER) {
            world.gather();
            if (world.reunion() && s.reconcile()) {
                world.clear();
                world.message("together");
            } else world.message("come");
        } else if (s.companion()) {
            for (Order order : Order.values()) {
                if (id.equals(order.name())) {
                    if (order == Order.HOME && !world.home()) { world.message("no_home"); return; }
                    s.order = order;
                    s.stay = world.present() ? world.actorPos() : world.here();
                    s.anchored = true;
                    world.halt();
                }
            }
            if (id.equals("name")) {
                s.name = "1".equals(s.name) ? "2" : "2".equals(s.name) ? "3" : "1";
                world.rename(s);
            }
        } else if (s.phase == Phase.CHOOSE && id.startsWith("final.")) {
            if (!world.bothNear()) {
                world.gather();
                world.message("wait");
                return;
            }
            if (id.equals("final.0") || id.equals("final.1")) finish(id.equals("final." + s.real) ? Ending.FRIEND : Ending.WRONG);
            if (id.equals("final.both")) finish(Ending.CHANCE);
            if (id.equals("final.alone")) finish(Ending.ALONE);
            if (id.equals("final.merge")) finish(Ending.MIRROR);
        } else if (s.ending == Ending.NONE) {
            if (id.equals("remember")) {
                if (!world.reunion()) { world.message("come"); return; }
                s.recent = world.memory();
                world.message("marked", s.recent);
            }
            for (int i = 1; i <= 3; i++) {
                if (!id.equals("word." + i)) continue;
                if (!world.reunion()) { world.message("come"); return; }
                s.word = i;
                s.overheard = world.listening();
                world.message(s.overheard ? "heard" : "safe");
            }
            if (!world.present() && (id.startsWith("test.") || id.startsWith("ask."))) world.message("wait");
            for (int i = 0; i < 2; i++) {
                if (!world.present()) continue;
                if (id.equals("ask." + i)) {
                    String reply = i == s.real ? s.recent : s.gift;
                    world.message("reply", i + 1, reply);
                }
                if (id.equals("test." + i)) {
                    int word = i == s.real || s.overheard ? s.word : 0;
                    world.message("reply", i + 1, world.translation("word." + word));
                }
            }
        }
        storage.changed();
    }
}
