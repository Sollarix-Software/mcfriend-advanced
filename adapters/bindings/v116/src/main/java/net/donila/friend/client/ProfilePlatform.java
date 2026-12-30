package net.donila.friend.client;

import net.donila.friend.entity.CompanionStyle;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.text.Text;

@ClientOnly
public abstract class ProfilePlatform {
    static void listen(java.util.function.Consumer<CompanionStyle.State> receive) {
        Platform.get().network().onClient(CompanionStyle.State.TYPE, (state, context) ->
            context.execute(() -> receive.accept(state)));
    }

    static boolean canUpdate() {
        return Platform.get().canSendToServer(CompanionStyle.Update.TYPE);
    }

    static java.util.UUID account() {
        com.mojang.authlib.GameProfile profile = net.minecraft.client.MinecraftClient.getInstance().getSession().getProfile();
        return profile.getId() != null ? profile.getId()
            : java.util.UUID.nameUUIDFromBytes(("OfflinePlayer:" + profile.getName()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    static int localSkin() { return BoryaSkin.selected().ordinal(); }

    public static Text displayName() {
        return CompanionProfile.name().isEmpty() ? new net.minecraft.text.TranslatableText("entity.mcfriend.borya") : new net.minecraft.text.LiteralText(CompanionProfile.name());
    }
}
