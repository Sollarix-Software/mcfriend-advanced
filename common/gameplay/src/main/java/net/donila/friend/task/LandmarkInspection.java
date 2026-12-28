package net.donila.friend.task;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Region memory and observations for loaded, visible structures. */
abstract class LandmarkInspection<W,P,V,D,T> extends LandmarkSurvey<W,P,V> {
    public static final double OFF_FROM_SPAWNER = 5.0;
    private static final Set<UUID> touched = Collections.synchronizedSet(new HashSet<>());
    private final Map<Long, Boolean> trial = new HashMap<>();
    private final Map<Long, Boolean> vault = new HashMap<>();

    abstract P unpack(long key);
    abstract double squared(P a, P b);
    abstract boolean inSight(W world, BoryaEntity who, V eyes, P pos);
    abstract V eyes(BoryaEntity who);
    abstract double squaredToCenter(P pos, V point);
    abstract Iterable<D> horizontal();
    abstract P adjacent(P pos, D direction, int dy);
    abstract boolean rail(W world, P pos);
    abstract boolean spawner(W world, P pos);
    abstract boolean monsters(W world, P pos, double radius, int maxAge);
    abstract boolean grounded(BoryaEntity who);
    abstract boolean amethystUnder(BoryaEntity who);
    abstract Iterable<T> carts(W world, BoryaEntity who, double radius);
    abstract double cartDistance(T cart, BoryaEntity who);
    abstract boolean unopened(T cart);
    abstract UUID cartId(T cart);
    abstract P cartPosition(T cart);
    abstract boolean cartVisible(W world, BoryaEntity who, T cart);
    abstract Underground.Meeting meeting(T cart, Set<String> tags);
    abstract boolean hasHallEntrance();
    abstract Boolean active(W world, P point, boolean isTrial);
    abstract String positionText(P point);

    static void touched(UUID id) { touched.add(id); }

    @Override final void noteDownEntrance(W world, BoryaEntity who) {
        P feet = pos(who);
        rememberSite(world, feet, Site.STRONGHOLD);
        rememberSite(world, feet, Site.CITY);
        if (hasHallEntrance()) rememberSite(world, feet, Site.HALL);
    }

    private void rememberSite(W world, P feet, Site type) {
        Long key = site(world, feet, type);
        if (key != null) entered.putIfAbsent(key, feet);
    }

    @Override final void forgetsFar(BoryaEntity who) {
        P feet = pos(who);
        entered.values().removeIf(point -> squared(point, feet) > 90000.0);
        trial.keySet().removeIf(key -> squared(unpack(key), feet) > 4096.0);
        vault.keySet().removeIf(key -> squared(unpack(key), feet) > 4096.0);
    }

    @Override final List<P> visible(W world, BoryaEntity who, List<P> cells, int limit) {
        V eye = eyes(who);
        List<P> result = new ArrayList<>();
        for (P cell : cells) {
            if (!inSight(world, who, eye, cell)) continue;
            result.add(cell);
            if (result.size() >= limit) break;
        }
        return result;
    }

    @Override final Underground.Meeting cartMeeting(W world, BoryaEntity who) {
        T nearest = null;
        double best = Double.MAX_VALUE;
        for (T cart : carts(world, who, 12.0)) {
            double distance = cartDistance(cart, who);
            if (distance >= best || distance > 144.0 || !unopened(cart) || touched.contains(cartId(cart))
                    || said.contains("c:" + cartId(cart)) || !cartVisible(world, who, cart)) continue;
            best = distance;
            nearest = cart;
        }
        if (nearest == null) return null;
        Long mine = site(world, cartPosition(nearest), Site.MINESHAFT);
        boolean again = mine != null && said.contains("m:" + mine);
        return meeting(nearest, again ? Collections.singleton("снова") : Collections.emptySet());
    }

    final void began(BoryaEntity who, Underground.Meeting in) {
        if (!Lines.MINE_MINECART.equals(in.kind()) || in.mob() == null || !ErrandWorld.server(who)) return;
        said.add("c:" + ErrandWorld.id(in.mob()));
        Long mine = who.building22().site(MinePort.server(who), ErrandWorld.block(in.mob()), Site.MINESHAFT);
        if (mine != null) said.add("m:" + mine);
    }

    @Override final P dungeonClean(W world, BoryaEntity who) {
        for (long key : dungeon) {
            P at = unpack(key);
            if (squared(at, pos(who)) > 100.0 || spawner(world, at)
                    || !inSight(world, who, eyes(who), at) || monsters(world, at, 10.0, -1)) continue;
            return at;
        }
        return null;
    }

    @Override final P climb(W world, BoryaEntity who) {
        for (long key : spawner.keySet()) {
            P at = unpack(key);
            if (squared(at, pos(who)) <= 256.0 && spawner(world, at) && monsters(world, at, 4.0, 60)) return at;
        }
        return null;
    }

    final boolean byActiveSpawner(java.util.function.ToDoubleFunction<P> distance,
            java.util.function.Predicate<P> present) {
        for (long key : spawner.keySet()) {
            P at = unpack(key);
            if (distance.applyAsDouble(at) < OFF_FROM_SPAWNER && present.test(at)) return true;
        }
        return false;
    }

    abstract double distanceFromEntrance(P pos, BoryaEntity who);

    @Override final boolean inside(long site, BoryaEntity who) {
        P entrance = entered.get(site);
        return entrance != null && distanceFromEntrance(entrance, who) >= 6.0;
    }

    @Override final List<V> lineRails(W world, BoryaEntity who) {
        List<P> initial = visible(world, who, overview.rails(), 1);
        if (initial.isEmpty()) return Collections.emptyList();
        List<V> points = new ArrayList<>();
        Set<P> seen = new HashSet<>();
        P now = initial.get(0);
        V eye = eyes(who);
        while (now != null && points.size() < 16) {
            points.add(railPoint(now));
            seen.add(now);
            P farthest = null;
            double far = -1;
            for (D direction : horizontal()) {
                for (int dy = -1; dy <= 1; dy++) {
                    P next = adjacent(now, direction, dy);
                    if (seen.contains(next) || !rail(world, next) || !inSight(world, who, eye, next)) continue;
                    double distance = squaredToCenter(next, eye);
                    if (distance > far) {
                        far = distance;
                        farthest = next;
                    }
                }
            }
            now = farthest;
        }
        return points;
    }

    @Override final void trialAndStores(W world, BoryaEntity who) {
        if (Underground.you(who) == null) return;
        if (!changed(world, who, overview.trial(), trial, true)) changed(world, who, overview.storage(), vault, false);
    }

    private boolean changed(W world, BoryaEntity who, List<P> points, Map<Long,Boolean> states, boolean isTrial) {
        for (P point : points) {
            Boolean current = active(world, point, isTrial);
            if (current == null) continue;
            Boolean previous = states.put(pack(point), current);
            if (!current || Boolean.TRUE.equals(previous) || !isTrial && previous == null) continue;
            look(who, center(point));
            Remark.say2(who, isTrial ? Lines.MINE_TRIAL : Lines.MINE_STORAGE, this);
            McFriend.LOGGER.info(isTrial ? "Боря: испытательный спавнер {} ожил" : "Боря: хранилище {} открылось ключом", positionText(point));
            return true;
        }
        return false;
    }

    public final boolean ring(BoryaEntity who) {
        return geodeSaw && who.met().met2(Lines.MINE_GEODE) <= 0 && grounded(who) && amethystUnder(who);
    }

    public final boolean youByGeode(BoryaEntity who) {
        V player = playerPosition(who);
        if (player == null) return false;
        for (P point : overview.crystal2()) if (distance(center(point), player) <= 6.0) return true;
        for (P point : overview.amethyst()) if (distance(center(point), player) <= 6.0) return true;
        return false;
    }

    final void saveLandmarks(CompanionTag tag) {
        CompanionTag memory = new CompanionTag();
        memory.putStrings("сказано", said);
        List<CompanionTag> entries = new ArrayList<>();
        spawner.forEach((key, value) -> {
            CompanionTag entry = new CompanionTag();
            entry.putLong("где", key);
            entry.putString("чей", value);
            entries.add(entry);
        });
        memory.putChildren("спавнеры", entries);
        memory.putLongArray("темницы", dungeon.stream().mapToLong(Long::longValue).toArray());
        memory.putBoolean("жеодуВидел", geodeSaw);
        tag.put("mcfriend_постройки", memory);
    }

    final void readLandmarks(CompanionTag tag) {
        if (!tag.contains("mcfriend_постройки")) return;
        CompanionTag memory = tag.child("mcfriend_постройки");
        said.clear();
        said.addAll(memory.strings("сказано"));
        spawner.clear();
        for (CompanionTag entry : memory.children("спавнеры")) spawner.put(entry.getLong("где"), entry.getString("чей"));
        dungeon.clear();
        for (long position : memory.getLongArray("темницы")) dungeon.add(position);
        geodeSaw = memory.getBoolean("жеодуВидел");
    }
}
