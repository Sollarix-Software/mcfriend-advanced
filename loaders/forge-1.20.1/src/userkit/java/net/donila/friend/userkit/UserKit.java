package net.donila.friend.userkit;

import java.util.Set;
import net.donila.friend.story.StoryHost;
import net.minecraftforge.fml.common.Mod;

@Mod("mcfriend_userkit")
public final class UserKit {
    public UserKit() {
        // Earlier development builds have the same mod version but predate StoryHost.
        try {
            register();
        } catch (LinkageError failure) {
            throw new IllegalStateException("host_incompatible: UserKit 0.1.0 requires MCFriend Advanced with StoryHost 1.0", failure);
        }
    }

    private static void register() {
        StoryHost.offer(
                new StoryHost.Descriptor(StoryHost.Kind.USERKIT, "0.1.0", "0.1.0", 1, 0, Set.of("stories.menu")),
                () -> new StoryHost.Menu("mcfriend_userkit.stories.description"));
    }
}
