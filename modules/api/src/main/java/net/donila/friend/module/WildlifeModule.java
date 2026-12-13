package net.donila.friend.module;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.IntegrationWorld;

public final class WildlifeModule implements FriendModule {
    public static final String NATURALIST = "naturalist";
    public static final String ALEXS_MOBS = "alexsmobs";

    private static final String NATURALIST_DANGERS = "alligator,bear,black_bear,boar,elephant,hippo,komodo_dragon,"
        + "lion,mammoth,rhino,snake,coral_snake,rattlesnake,tiger";
    private static final String ALEX_DANGERS = "grizzly_bear,crocodile,bone_serpent,komodo_dragon,tiger,orca,elephant,"
        + "centipede_head,froststalker,void_worm,void_worm_part,warped_mosco,dropbear";
    private static final Set<String> naturalistDangers = new HashSet<>();
    private static final Set<String> alexDangers = new HashSet<>();

    private final String id;
    private final String title;

    private WildlifeModule(String id, String title) {
        this.id = id;
        this.title = title;
    }

    static void register() {
        settings(NATURALIST, NATURALIST_DANGERS, naturalistDangers);
        settings(ALEXS_MOBS, ALEX_DANGERS, alexDangers);
        FriendModules.register(NATURALIST, NATURALIST, () -> new WildlifeModule(NATURALIST, "Naturalist"));
        FriendModules.register(ALEXS_MOBS, ALEXS_MOBS, () -> new WildlifeModule(ALEXS_MOBS, "Alex's Mobs"));
    }

    private static void settings(String id, String defaults, Set<String> dangers) {
        FriendModules.define(id + ".avoidance", "true");
        FriendModules.define(id + ".remarks", "true");
        FriendModules.define(id + ".diary", "true");
        FriendModules.define(id + ".dangerousSpecies", defaults);
        dangers.clear();
        for (String value : FriendModules.value(id + ".dangerousSpecies").split(",")) {
            if (!value.trim().isEmpty()) dangers.add(value.trim());
        }
    }

    public static boolean enabled() {
        return FriendModules.enabled(NATURALIST) || FriendModules.enabled(ALEXS_MOBS);
    }

    public static boolean dangerous(String namespace, String species) {
        if (NATURALIST.equals(namespace)) {
            return naturalistDangers.contains(species) && FriendModules.enabled(NATURALIST)
                && FriendModules.option(NATURALIST + ".avoidance", true);
        }
        return ALEXS_MOBS.equals(namespace) && alexDangers.contains(species) && FriendModules.enabled(ALEXS_MOBS)
            && FriendModules.option(ALEXS_MOBS + ".avoidance", true);
    }

    @Override public String id() { return this.id; }

    @Override public void tick(BoryaEntity borya) {
        if (!IntegrationWorld.interval(borya, 40) || borya.perished() || borya.inFaint() || borya.isSleeping()) return;
        if (FriendModules.option(this.id + ".remarks", true) || FriendModules.option(this.id + ".diary", true)) {
            IntegrationWorld.observeWildlife(borya, this);
        }
    }

    public void observe(BoryaEntity borya, String species, String name, boolean tamed) {
        String key = this.id + ":" + species;
        long now = IntegrationWorld.time(borya);
        if (FriendModules.option(this.id + ".diary", true) && borya.diary().rememberWildlife("diary:" + key)) {
            borya.diary().write(now, "видели вместе", "", name, 1, this.title);
        }
        if (borya.bubble().say() || !FriendModules.option(this.id + ".remarks", true)
                || borya.diary().remembersWildlife("remark:" + key)) return;
        boolean danger = !tamed && (NATURALIST.equals(this.id) ? naturalistDangers : alexDangers).contains(species);
        if (!danger && (!borya.tasks().withoutDoes() || borya.runsAwayNow())) return;
        String line = danger ? "wildlife_danger" : "wildlife_spotted";
        if (Remark.say2(borya, McFriend.id(line), null, Collections.emptySet(), Collections.emptySet(),
                Collections.singletonMap("вещь", name))) {
            borya.diary().rememberWildlife("remark:" + key);
        }
    }
}
