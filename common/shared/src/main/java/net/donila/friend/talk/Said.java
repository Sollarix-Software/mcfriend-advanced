package net.donila.friend.talk;

import net.donila.friend.platform.CompanionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public final class Said extends SpeechHistory<ResourceLocation> {
    public Said() { super(Said::term); }

    public static long term(ResourceLocation kind) {
        return duration(kind, kind.getPath(), Lines::rain, Lines::water, Lines::thunder, Lines::afraid);
    }

    @Override protected ResourceLocation parse(String key) { return ResourceLocation.tryParse(key); }
    public void save(CompoundTag tag) { write(new CompanionTag(tag)); }
    public void load(CompoundTag tag, long now) { read(new CompanionTag(tag), now); }
}
