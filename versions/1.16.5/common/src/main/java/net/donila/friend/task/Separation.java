package net.donila.friend.task;

import net.minecraft.nbt.NbtCompound;

public final class Separation extends Reunion {
    public void save(NbtCompound tag) {
        tag.putLong("РазлукаВрозь", this.apart);
    }

    public void load(NbtCompound tag) {
        apart(tag.getLong("РазлукаВрозь"));
    }
}

