package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import java.io.InputStream;
import java.util.Optional;
import net.donila.friend.McFriend;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

@ClientOnly
final class SkillResources {
    private SkillResources() {}

    static SkillClip loaded(ResourceManager resources) {
        Optional<Resource> r = resources.getResource(McFriend.id("skills/clip.json"));
        if (r.isEmpty()) {
            return null;
        }

        try (InputStream in = r.get().open()) {
            return SkillClip.readIt(in);
        } catch (Exception trouble) {
            McFriend.LOGGER.warn("Навыки: удар меча не прочитался — {}", trouble.toString());
            return null;
        }
    }
}
