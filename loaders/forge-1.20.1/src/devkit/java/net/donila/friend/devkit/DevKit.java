package net.donila.friend.devkit;

import java.util.Set;
import net.donila.friend.story.StoryHost;
import net.minecraftforge.fml.common.Mod;

@Mod("mcfriend_devkit")
public final class DevKit {
    public DevKit() {
        // Earlier development builds have the same mod version but predate StoryHost.
        try {
            register();
        } catch (LinkageError failure) {
            throw new IllegalStateException("host_incompatible: DevKit 0.1.0 requires MCFriend Advanced with StoryHost 1.0", failure);
        }
    }

    private static void register() {
        StoryHost.offer(
                new StoryHost.Descriptor(StoryHost.Kind.DEVKIT, "0.1.0", "0.1.0", 1, 0, Set.of("stories.menu")),
                () -> new StoryHost.Menu("mcfriend_devkit.stories.description"));
    }
}
