package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

final class CompanionTags {
    private CompanionTags() {}

    static void read(CompanionRegistry registry, CompoundTag tag) {
        CompoundTag owners = tag.getCompound("Owners");
        Map<UUID, UUID> entries = new HashMap<>();
        for (String key : owners.getAllKeys()) {
            if (owners.hasUUID(key)) entries.put(UUID.fromString(key), owners.getUUID(key));
        }
        UUID legacy = tag.hasUUID("LegacyEntity") ? tag.getUUID("LegacyEntity") : null;
        UUID owner = tag.hasUUID("LegacyOwner") ? tag.getUUID("LegacyOwner") : null;
        registry.story = new net.donila.friend.platform.CompanionTag(tag).getInt("Impostor");
        registry.restore(tag.contains("Personal") ? tag.getBoolean("Personal") : null, entries, legacy, owner);
    }

    static CompoundTag save(CompanionRegistry registry, CompoundTag tag) {
        CompoundTag owners = new CompoundTag();
        registry.save((owner, entity) -> owners.putUUID(owner.toString(), entity));
        tag.put("Owners", owners);
        if (registry.legacyEntity() != null) tag.putUUID("LegacyEntity", registry.legacyEntity());
        if (registry.legacyOwner() != null) tag.putUUID("LegacyOwner", registry.legacyOwner());
        tag.putBoolean("Personal", registry.personal());
        if (registry.story > 0) tag.putInt("Impostor", registry.story);
        return tag;
    }
}
