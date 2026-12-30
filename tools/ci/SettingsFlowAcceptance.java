package net.donila.friend.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.client.SettingsFlow.View;
import net.donila.friend.entity.EarStyle;

public final class SettingsFlowAcceptance {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        UUID player = UUID.randomUUID(), guest = UUID.randomUUID();
        Map<String, String> disk = new HashMap<>();
        SettingsFlow draft = new SettingsFlow(player, disk::get, 3);
        check(!draft.saved() && draft.skin == 3 && draft.scarf == -1, "preserve legacy fallback");
        check(draft.ears == EarStyle.AUTO, "new profile matches coat");
        check(!draft.saveProfile(), "unchanged appearance must keep the existing world style");
        draft.open(View.GLOW);
        check(!draft.saveProfile(), "settings-only save should not activate a profile");
        draft.open(View.APPEARANCE);
        draft.rename("  Мурзик  ");
        draft.skin(5);
        draft.scarf(9);
        draft.ears(EarStyle.encode(EarStyle.NOTCHED, false));
        draft.open(View.AI);
        check(draft.saveProfile() && disk.isEmpty(), "changes are staged");
        draft.open(View.APPEARANCE);
        check(draft.settings() == View.AI && draft.skin == 5 && draft.scarf == 9, "tab navigation");
        disk.putAll(draft.values());
        SettingsFlow read = new SettingsFlow(player, disk::get, 0);
        check(read.saved() && "Мурзик".equals(read.name) && read.skin == 5 && read.scarf == 9, "profile round trip");
        check(read.ears == EarStyle.encode(EarStyle.NOTCHED, false), "ear settings lost");
        disk.remove("profile." + player + ".ears");
        check(new SettingsFlow(player, disk::get, 0).ears == EarStyle.NONE, "old profile gained ears");
        disk.put("profile." + player + ".ears", "999");
        check(new SettingsFlow(player, disk::get, 0).ears == EarStyle.NONE, "invalid ears");
        check(!new SettingsFlow(guest, disk::get, 1).saved(), "profile leaked to another account");
        read.reset();
        check(new SettingsFlow(player, disk::get, 0).scarf == 9, "cancel reset");
        disk.putAll(read.values());
        read = new SettingsFlow(player, disk::get, 2);
        check(read.saved() && read.name.isEmpty() && read.skin == 0 && read.scarf == -1, "explicit default");
        check(read.ears == EarStyle.AUTO, "reset ears");
        disk.put("profile." + player + ".scarf", "10");
        check(!new SettingsFlow(player, disk::get, 0).saved(), "out of range scarf");
        disk.put("profile." + player + ".scarf", "broken");
        check(!new SettingsFlow(player, disk::get, 0).saved(), "corrupt data");
        disk.remove("profile." + player + ".skin");
        check(!new SettingsFlow(player, disk::get, 0).saved(), "incomplete profile");
        System.out.println("CI_SETTINGS_FLOW_OK");
    }
}
