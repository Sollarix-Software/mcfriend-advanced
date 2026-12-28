package net.donila.friend.client;

import net.donila.friend.client.McFriendClient.Keys;
import net.donila.friend.client.glow.PointerHud;
import net.donila.friend.client.skills.SkillsScreen;
import net.donila.friend.client.wheel.WheelScreen;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.talk.Language;
import net.donila.friend.wheel.WheelAsk;

/** Consume even blocked bindings, so a press inside another screen cannot leak into the next tick. */
@ClientOnly
final class ClientKeys {
    private ClientKeys() {}

    static void disconnect() {
        net.donila.friend.debug.ActionLog.close(true);
        PointerHud.reset();
        PathDebugRenderer.forget();
        RouteDebugRenderer.forget();
        BoxRenderer.forget();
        PlacedRenderer.forget();
        BedPawRenderer.forget();
        CraftingTableGhost.forget();
    }

    static void tick(Keys keys) {
        WalkerWatch.tick(keys.client);
        Tracer.tick(keys.client);
        boolean may = SkillsScreen.mayOpens(keys.client);
        while (keys.pressed(McFriendClient.openSkills)) {
            if (may && keys.screen() == null) keys.skills();
        }
        if (keys.screen() == null && keys.client.player != null && MineProgress.inGame()) keys.returned();
        if (SkillsScreen.mineAtOnceNow && keys.client.player != null) {
            if (keys.screen() == null) keys.skills();
            else if (keys.screen() instanceof SkillsScreen) ((SkillsScreen)keys.screen()).mineIfMay();
        }
        while (keys.pressed(McFriendClient.openMark)) {
            if (keys.screen() == null && keys.client.player != null) MarkScreen.opens2(keys.client);
        }
        boolean wheelMay = WheelScreen.mayOpens(keys.client);
        while (keys.pressed(McFriendClient.openWheel)) {
            if (wheelMay && keys.screen() == null && keys.client.player != null)
                Platform.get().sendToServer(new WheelAsk(keys.look()));
        }

        while (keys.pressed(McFriendClient.togglePlaced)) {
            if (keys.legacyZones()) {
                int mode = PlacedRenderer.toggle();
                message(keys, mode == 1 ? "[дом] поставленное игроком" : mode == 2 ? "[дом] примерная зона" : "[дом] скрыто");
            } else {
                message(keys, PlacedRenderer.toggleZones()
                    ? "[дом] зоны ВКЛ (зелёный = дом, оранжевый = времянка, красный = старый)" : "[дом] зоны СКРЫТЫ");
            }
        }
        PlacedRenderer.tick(keys.client);
        while (keys.pressed(McFriendClient.toggleRoute)) {
            int mode = RouteDebugRenderer.cycle();
            FaceLayer.lasers(mode != 0);
            message(keys, mode == 1 ? "[маршрут] плитки" : mode == 2 ? "[маршрут] плитки с номерами" : "[маршрут] выключено");
        }
        while (keys.pressed(McFriendClient.togglePaths)) {
            PathDebugRenderer.toggle();
            message(keys, PathDebugRenderer.isEnabled() ? "[маршруты] показ включён" : "[маршруты] показ выключен");
        }
        while (keys.pressed(McFriendClient.toggleEyes)) {
            EyesDebugRenderer.toggle();
            message(keys, EyesDebugRenderer.isEnabled() ? "[глаза] показ фильтров включён" : "[глаза] показ фильтров выключен");
        }
    }

    private static void message(Keys keys, String russian) {
        if (keys.client.player != null) keys.message(Language.tr(russian));
    }
}
