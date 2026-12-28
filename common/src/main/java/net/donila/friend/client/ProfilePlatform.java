package net.donila.friend.client;

import net.donila.friend.entity.CompanionStyle;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.network.chat.Component;

@ClientOnly
public abstract class ProfilePlatform {
    static void listen(java.util.function.Consumer<CompanionStyle.State> receive) {
        Platform.get().network().onClient(CompanionStyle.State.TYPE, (state, context) ->
            context.execute(() -> receive.accept(state)));
    }

    static boolean canUpdate() {
        return Platform.get().canSendToServer(CompanionStyle.Update.TYPE);
    }

    static int localSkin() { return BoryaSkins.get().id(); }

    public static Component displayName() {
        return CompanionProfile.name().isEmpty() ? Component.translatable("entity.mcfriend.borya") : Component.literal(CompanionProfile.name());
    }
}
