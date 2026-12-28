package net.donila.friend.client;

import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import java.lang.reflect.Field;
import java.util.Map;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;

@ClientOnly
final class TabTexture {
    private TabTexture() {}

    private static Field texturesField;
    private static Field pendingField;

    @SuppressWarnings("unchecked")
    static void set(PlayerInfo info, ResourceLocation TEXTURE) throws ReflectiveOperationException {
        if (texturesField == null) {
            texturesField = findField(Map.class);
            pendingField = findField(boolean.class);
        }
        pendingField.setBoolean(info, true);
        ((Map<MinecraftProfileTexture.Type, ResourceLocation>) texturesField.get(info))
            .put(MinecraftProfileTexture.Type.SKIN, TEXTURE);
    }

    private static Field findField(Class<?> type) throws NoSuchFieldException {
        for (Field field : PlayerInfo.class.getDeclaredFields()) {
            if (field.getType() == type) {
                field.setAccessible(true);
                return field;
            }
        }
        throw new NoSuchFieldException(type.getName() + " field in " + PlayerInfo.class.getName());
    }
}
