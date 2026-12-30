package net.donila.friend.client;

import net.donila.friend.entity.CompanionStyle;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.network.chat.Component;

@ClientOnly
public abstract class ProfilePlatform {
    static void listen(java.util.function.Consumer<CompanionStyle.State> receive) {
        CompanionStyle.State.KIND.onClient((state, context) ->
            context.execute(() -> receive.accept(state)));
    }

    static boolean canUpdate() {
        return CompanionStyle.Update.KIND.canSendToServer();
    }

    static java.util.UUID account() {
        var profile = net.minecraft.client.Minecraft.getInstance().getUser();
        return profile.getProfileId() != null ? profile.getProfileId()
            : java.util.UUID.nameUUIDFromBytes(("OfflinePlayer:" + profile.getName()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    static int localSkin() { return BoryaSkins.get().id(); }

    public static Component displayName() {
        return CompanionProfile.name().isEmpty() ? Component.translatable("entity.mcfriend.borya") : Component.literal(CompanionProfile.name());
    }
}
