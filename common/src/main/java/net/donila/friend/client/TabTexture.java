package net.donila.friend.client;

import java.lang.reflect.Field;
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
        for (Field field : PlayerInfo.class.getDeclaredFields()) {
            if (field.getType() == Supplier.class) {
                field.setAccessible(true);
                return field;
            }
        }
        throw new NoSuchFieldException("Supplier field in " + PlayerInfo.class.getName());
    }
}
