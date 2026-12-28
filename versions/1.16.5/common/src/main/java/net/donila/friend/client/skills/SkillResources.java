package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import java.io.InputStream;
import java.util.Optional;
import net.donila.friend.McFriend;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;

@ClientOnly
final class SkillResources {
    private SkillResources() {}

    static SkillClip loaded(ResourceManager resources) {
        try {
            Resource r = resources.getResource(McFriend.id("skills/clip.json"));
            if (r == null) {
                return null;
            }
            try (InputStream in = r.getInputStream()) {
                return SkillClip.readIt(in);
            }
        }
        catch (Exception trouble) {
            McFriend.LOGGER.warn("Навыки: удар меча не прочитался — {}", trouble.toString());
            return null;
        }
    }
}
