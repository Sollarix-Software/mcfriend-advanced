package net.donila.friend.task;

import java.util.Collections;
import java.util.List;

/** Nearby landmarks sorted by distance to the observer. */
final class LandmarkView<P> {
    private final List<P> spawner;
    private final List<P> rails;
    private final List<P> props;
    private final List<P> spider;
    private final List<P> shelf;
    private final List<P> frameBox;
    private final List<P> screamer;
    private final List<P> trial;
    private final List<P> storage;
    private final List<P> crystal2;
    private final List<P> amethyst;
    private final List<P> bones;
    private final List<P> obsidian;
    private final List<P> rockShort;
    private final List<P> moss;
    private final List<P> hall;

    static <P> LandmarkView<P> empty() {
        List<P> none = Collections.emptyList();
        return new LandmarkView<>(none, none, none, none, none, none, none, none, none, none, none, none, none, none, none, none);
    }

    LandmarkView(List<P> spawner,
                 List<P> rails,
                 List<P> props,
                 List<P> spider,
                 List<P> shelf,
                 List<P> frameBox,
                 List<P> screamer,
                 List<P> trial,
                 List<P> storage,
                 List<P> crystal2,
                 List<P> amethyst,
                 List<P> bones,
                 List<P> obsidian,
                 List<P> rockShort,
                 List<P> moss,
                 List<P> hall) {
        this.spawner = spawner;
        this.rails = rails;
        this.props = props;
        this.spider = spider;
        this.shelf = shelf;
        this.frameBox = frameBox;
        this.screamer = screamer;
        this.trial = trial;
        this.storage = storage;
        this.crystal2 = crystal2;
        this.amethyst = amethyst;
        this.bones = bones;
        this.obsidian = obsidian;
        this.rockShort = rockShort;
        this.moss = moss;
        this.hall = hall;
    }

    List<P> spawner() { return spawner; }
    List<P> rails() { return rails; }
    List<P> props() { return props; }
    List<P> spider() { return spider; }
    List<P> shelf() { return shelf; }
    List<P> frameBox() { return frameBox; }
    List<P> screamer() { return screamer; }
    List<P> trial() { return trial; }
    List<P> storage() { return storage; }
    List<P> crystal2() { return crystal2; }
    List<P> amethyst() { return amethyst; }
    List<P> bones() { return bones; }
    List<P> obsidian() { return obsidian; }
    List<P> rockShort() { return rockShort; }
    List<P> moss() { return moss; }
    List<P> hall() { return hall; }
}
