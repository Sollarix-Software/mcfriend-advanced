package net.donila.friend.task;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.Platform;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Server events that can update a companion's map of underground landmarks. */
final class LandmarkEvents {
    private LandmarkEvents() {}
    private static final List<Buildings.Portal> waiting = new ArrayList<>();

    static boolean noticed(BoryaEntity who, Buildings.Encounter encounter, Object source) {
        if (encounter.kind == null) return false;
        long now = ErrandWorld.time(who);
        if (Lines.MINE_WARDEN.equals(encounter.kind)) {
            if (now - who.building22().wardenIn >= 200L && Remark.say2(who, encounter.kind, source)) {
                who.building22().wardenIn = now;
                McFriend.LOGGER.info("Боря: Варден — «уходим»");
            }
            who.underGround().willSayAboutIt(encounter.mob);
            return true;
        }
        if (who.met().met2(encounter.kind) > 0 || !Remark.say2(who, encounter.kind, null)) return false;
        who.met().met(encounter.kind);
        who.underGround().willSayAboutIt(encounter.mob);
        McFriend.LOGGER.info("Боря: {} впервые", encounter.kind.getPath());
        return true;
    }

    static void register() {
        Platform.get().events().blockBroken((level, player, where, state, block) -> {
            if (!Buildings.server(level) || player.isSpectator()) return;
            if (Buildings.isSpawner(state)) {
                String type = Buildings.spawnerId(block);
                for (BoryaEntity who : Buildings.near(level, where, 24.0)) who.building22().spawnerBroke(who, where, type);
            }
            if (Buildings.infested(level, where, state)) {
                for (BoryaEntity who : Buildings.near(level, where, 16.0)) who.building22().silverfish(who);
            }
        });
        Platform.get().events().useBlock((player, level, hand, hit) -> {
            if (Buildings.server(level) && !player.isSpectator()) {
                Buildings.Portal check = new Buildings.Portal(level, hit);
                if (check.frame() && Buildings.eye(player, hand)) {
                    check.edge = true;
                } else if (Buildings.lighter(player, hand)) {
                    check.next();
                } else {
                    return Buildings.pass();
                }
                check.expires = check.now() + 5;
                waiting.add(check);
            }
            return Buildings.pass();
        });
        Platform.get().events().useEntity((player, level, hand, target, hit) -> {
            if (!Buildings.client(level) && Buildings.cart(target)) LandmarkInspection.touched(ErrandWorld.id(target));
            return Buildings.pass();
        });
        Platform.get().events().attackEntity((player, level, hand, target, hit) -> {
            if (!Buildings.client(level) && Buildings.cart(target)) LandmarkInspection.touched(ErrandWorld.id(target));
            return Buildings.pass();
        });
        Platform.get().events().serverTickEnd(server -> poll());
    }

    private static void poll() {
        if (waiting.isEmpty()) return;
        for (Buildings.Portal check : new ArrayList<>(waiting)) {
            if (locate(check)) {
                waiting.remove(check);
                for (BoryaEntity who : Buildings.near(check.world, check.found, 32.0)) {
                    who.building22().portal(who, check.edge, check.found);
                }
            } else if (check.now() > check.expires) {
                waiting.remove(check);
            }
        }
    }

    static <P> P firstPortal(Iterable<P> cells, java.util.function.Predicate<P> portal, java.util.function.UnaryOperator<P> fixed) {
        for (P cell : cells) if (portal.test(cell)) return fixed.apply(cell);
        return null;
    }

    private static boolean locate(Buildings.Portal check) {
        return check.search(check.edge ? 3 : 2);
    }
}
