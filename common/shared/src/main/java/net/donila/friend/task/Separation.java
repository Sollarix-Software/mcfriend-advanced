package net.donila.friend.task;

import net.minecraft.nbt.CompoundTag;

public final class Separation extends Reunion {
    public void save(CompoundTag tag) {
        tag.putLong("РазлукаВрозь", this.apart);
    }

    public void load(CompoundTag tag) {
        apart(tag.getLong("РазлукаВрозь"));
    }
}
