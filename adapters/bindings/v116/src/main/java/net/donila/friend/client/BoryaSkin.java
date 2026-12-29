package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.util.Identifier;

/** Локальный окрас из borya.skin для спутников без сохранённого скина. */
@ClientOnly
public enum BoryaSkin {
    BLACK, GINGER, SILVER, CALICO, SIAMESE, TUXEDO;

    public static final String CONFIG_KEY = LocalCoats.CONFIG_KEY;
    private static final BoryaSkin[] ALL = values();
    private final Identifier texture = McFriend.id("textures/entity/borya/" + LocalCoats.key(ordinal()) + ".png");

    public String id() { return LocalCoats.key(ordinal()); }
    public String translationKey() { return LocalCoats.label(ordinal()); }
    public Identifier texture() { return texture; }
    public static BoryaSkin selected() { return ALL[LocalCoats.selected()]; }
    public static void load() { LocalCoats.load(); }
    public static BoryaSkin cycle() { return ALL[LocalCoats.cycle()]; }
    public static BoryaSkin byId(String id) { return ALL[LocalCoats.byKey(id)]; }
}
