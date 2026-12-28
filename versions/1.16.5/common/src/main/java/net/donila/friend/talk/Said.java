package net.donila.friend.talk;

import net.donila.friend.platform.CompanionTag;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;

public final class Said extends SpeechHistory<Identifier> {
    public Said() { super(Said::term); }

    public static long term(Identifier kind) {
        return duration(kind, kind.getPath(), Lines::rain, Lines::water, Lines::thunder, Lines::afraid);
    }

    @Override protected Identifier parse(String key) { return Identifier.tryParse(key); }
    public void save(NbtCompound tag) { write(new CompanionTag(tag)); }
    public void load(NbtCompound tag, long now) { read(new CompanionTag(tag), now); }
}
