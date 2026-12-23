package net.donila.friend.client;

import net.donila.friend.entity.CompanionStyle;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.network.chat.Component;

@ClientOnly
public final class CompanionProfile {
    private static CompanionStyle.State current;

    private CompanionProfile() {}

    public static void register() {
        Platform.get().network().onClient(CompanionStyle.State.TYPE, (state, context) ->
            context.execute(() -> {
                current = state;
                ModSettingsScreen.companionAvailable(!state.named());
            }));
        Platform.get().client().playDisconnect((player, client) -> {
            current = null;
            ModSettingsScreen.companionDisconnected();
        });
    }

    public static boolean available() {
        return current != null;
    }

    public static String name() {
        return current == null ? "" : current.name();
    }

    public static Component displayName() {
        return name().isEmpty() ? Component.translatable("entity.mcfriend.borya") : Component.literal(name());
    }

    public static int skin() {
        return current == null || current.skin() < 0 ? BoryaSkins.get().id() : current.skin();
    }

    public static void applyPreview(net.donila.friend.entity.BoryaEntity doll) {
        if (current != null) doll.previewCoat(current.coat(), current.skin());
    }

    public static void update(String name, int skin) {
        if (available() && Platform.get().canSendToServer(CompanionStyle.Update.TYPE)) {
            Platform.get().sendToServer(new CompanionStyle.Update(name, skin));
        }
    }
}
