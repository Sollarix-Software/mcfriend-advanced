package net.donila.friend.devkit;

import java.util.Set;
import net.donila.friend.story.StoryHost;
import net.minecraftforge.fml.common.Mod;

@Mod("mcfriend_devkit")
public final class DevKit {
    public DevKit() {
        StoryHost.offer(
                new StoryHost.Descriptor(StoryHost.Kind.DEVKIT, "0.1.0", "0.1.0", 1, 0, Set.of("stories.menu")),
                () -> new StoryHost.Menu("mcfriend_devkit.stories.description"));
    }
}
