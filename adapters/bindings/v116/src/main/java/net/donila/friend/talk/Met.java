package net.donila.friend.talk;

import net.minecraft.util.Identifier;

public final class Met extends Encounters<Identifier> {
    @Override protected Identifier parse(String key) { return Identifier.tryParse(key); }
}
