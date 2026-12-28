package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Локальный окрас из borya.skin для спутников без сохранённого скина. */
@ClientOnly
public final class BoryaSkins {
    public static final String CONFIG_KEY = LocalCoats.CONFIG_KEY;
    public static final int DEFAULT_ID = 0;
    private static final List<Skin> SKINS = java.util.stream.IntStream.range(0, LocalCoats.count())
        .mapToObj(i -> skin(i, LocalCoats.key(i), LocalCoats.label(i))).toList();

    private BoryaSkins() {}

    public static List<Skin> skins() { return SKINS; }
    public static Skin get() { return SKINS.get(LocalCoats.selected()); }
    public static Skin byId(int id) { return SKINS.get(LocalCoats.index(id)); }
    public static Skin byKey(String key) { return SKINS.get(LocalCoats.byKey(key)); }
    public static void set(int id) { LocalCoats.set(id); }
    public static void set(Skin skin) { set(skin == null ? DEFAULT_ID : skin.id()); }
    public static void save() { LocalCoats.save(); }
    public static Skin cycle() { return SKINS.get(LocalCoats.cycle()); }

    private static Skin skin(int id, String key, String translationKey) {
        return new Skin(id, key, translationKey, McFriend.id("textures/entity/skins/borya_" + key + ".png"));
    }

    public static final class Skin {
        private final int id;
        private final String key;
        private final String translationKey;
        private final ResourceLocation texture;

        private Skin(int id, String key, String translationKey, ResourceLocation texture) {
            this.id = id;
            this.key = key;
            this.translationKey = translationKey;
            this.texture = texture;
        }

        public int id() {
            return this.id;
        }

        public String key() {
            return this.key;
        }

        /** Ключ перевода названия, например {@code mcfriend.skin.black}. */
        public String translationKey() {
            return this.translationKey;
        }

        public Component name() {
            return Component.translatable(this.translationKey);
        }

        public ResourceLocation texture() {
            return this.texture;
        }
    }
}
