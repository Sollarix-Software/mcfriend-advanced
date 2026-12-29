package net.donila.friend.client;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.util.function.Supplier;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

@ClientOnly
final class TabTexture {
    private TabTexture() {}

    private static Field skinField;

    @SuppressWarnings("unchecked")
    static void set(PlayerInfo info, ResourceLocation TEXTURE) throws ReflectiveOperationException {
        if (skinField == null) {
            skinField = findSkinField();
        }
        PlayerSkin skin = new PlayerSkin(TEXTURE, null, null, null, PlayerSkin.Model.WIDE, true);
        Supplier<PlayerSkin> lookup = () -> skin;
        skinField.set(info, lookup);
    }

    private static Field findSkinField() throws NoSuchFieldException {
        Field match = null;
        for (Field field : PlayerInfo.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.getType() != Supplier.class) continue;
            if (!(field.getGenericType() instanceof ParameterizedType type)
                || type.getActualTypeArguments()[0] != PlayerSkin.class) continue;
            if (match != null) throw new NoSuchFieldException("Ambiguous PlayerInfo skin suppliers");
            match = field;
        }
        if (match == null) throw new NoSuchFieldException("PlayerInfo skin supplier unavailable");
        match.setAccessible(true);
        return match;
    }
}
