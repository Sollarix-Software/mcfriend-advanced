package net.donila.friend.client;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.tab.BoryaTab;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;

/**
 * Подменяет голову в Tab у записи Бори (см. {@link BoryaTab}) на его лицо.
 *
 * <p>Идея и исходный код: Megrmdir (обсуждение #79, issue #80); текстура его же.
 */
@ClientOnly
public final class BoryaTabIcon {
    private static final ResourceLocation TEXTURE = McFriend.id("textures/gui/borya_tab.png");

    /** Записи, у которых голова уже подменена; слабые ссылки, чтобы не держать записи ушедших игроков. */
    private static final Set<PlayerInfo> DONE = Collections.newSetFromMap(new WeakHashMap<>());

    private static boolean broken;

    private BoryaTabIcon() {
    }

    public static void tick(Minecraft game) {
        if (broken || game.getConnection() == null) {
            return;
        }
        for (PlayerInfo info : game.getConnection().getOnlinePlayers()) {
            if (!DONE.contains(info) && info.getProfile().getProperties().containsKey(BoryaTab.ICON_MARK)) {
                DONE.add(info);
                replaceSkin(info);
            }
        }
    }

    private static void replaceSkin(PlayerInfo info) {
        try {
            TabTexture.set(info, TEXTURE);
        } catch (ReflectiveOperationException | RuntimeException e) {
            broken = true;
            McFriend.LOGGER.warn("Таб: не удалось подменить голову Бори, останется голова по умолчанию: {}", e.toString());
        }
    }
}
