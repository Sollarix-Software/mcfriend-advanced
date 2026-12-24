package net.donila.friend.tooltip;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Meter;
import net.donila.friend.meter.Meters;
import net.donila.friend.module.FriendModules;
import net.donila.friend.okno.TaskLine;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Read-only Jade/WTHIT snapshot. The server never serializes Borya's inventory or owner UUID.
 * Until #161 stores a reliable owner, detailed health, task and needs go out only when exactly
 * one living non-spectator player is online and that player is the viewer.
 */
public final class CompanionTooltip {
    public static final String SNAPSHOT_TAG = "mcfriend:companion";
    public static final String JADE = "jade";
    public static final String WTHIT = "wthit";
    private static final double RANGE = 64.0;
    private static final Set<String> STATES = Set.of(
        "mcfriend.tooltip.companion",
        "mcfriend.tooltip.sleeping",
        "mcfriend.tooltip.fainted",
        "mcfriend.tooltip.unconscious"
    );
    private static final Set<String> GUEST_KEYS = Set.of("entity", "name", "state");
    private static volatile List<String> lastShown = List.of();

    private CompanionTooltip() {
    }

    public static boolean enabled(String integration) {
        return FriendModules.option(integration, true);
    }

    public static CompoundTag snapshot(BoryaEntity who, Player viewer) {
        CompoundTag result = new CompoundTag();
        if (!(viewer instanceof ServerPlayer player) || who.level().isClientSide || who.level() != player.level()
                || !who.isAlive() || !player.isAlive() || player.distanceTo(who) > RANGE) {
            return result;
        }
        result.putUUID("entity", who.getUUID());
        result.putString("name", who.getName().getString());
        result.putString("state", stateKey(who));
        if (!reliableOwner(player)) {
            return result;
        }
        CompoundTag owner = new CompoundTag();
        owner.putFloat("health", who.getHealth());
        owner.putFloat("healthMax", who.getMaxHealth());
        String task = PlayerLanguage.tr(player, TaskLine.from(who).lines());
        if (task.length() > 120) {
            task = task.substring(0, 120);
        }
        owner.putString("task", task);
        owner.putInt("satiety", percent(who, Meters.SATIETY));
        owner.putInt("energy", percent(who, Meters.ENERGY));
        result.put("owner", owner);
        result.putUUID("viewer", player.getUUID());
        return result;
    }

    public static void write(CompoundTag data, BoryaEntity who, Player viewer, String integration) {
        data.remove(SNAPSHOT_TAG);
        if (!enabled(integration)) {
            return;
        }
        CompoundTag snap = snapshot(who, viewer);
        if (!snap.isEmpty()) {
            data.put(SNAPSHOT_TAG, snap);
        }
    }

    public static List<Component> lines(CompoundTag data, BoryaEntity who, Player viewer) {
        List<Component> result = new ArrayList<>();
        if (data == null || !data.contains(SNAPSHOT_TAG)) {
            return result;
        }
        CompoundTag snap = data.getCompound(SNAPSHOT_TAG);
        if (!snap.hasUUID("entity") || !who.getUUID().equals(snap.getUUID("entity"))) {
            return result;
        }
        String name = snap.getString("name");
        if (!name.isEmpty()) {
            result.add(Component.literal(name));
        }
        String state = snap.getString("state");
        if (STATES.contains(state)) {
            result.add(Component.translatable(state));
        }
        if (viewer == null || !snap.hasUUID("viewer") || !viewer.getUUID().equals(snap.getUUID("viewer"))
                || !snap.contains("owner")) {
            lastShown = result.stream().map(Component::getString).toList();
            return result;
        }
        CompoundTag owner = snap.getCompound("owner");
        result.add(Component.translatable("mcfriend.tooltip.health", formatHealth(owner.getFloat("health")),
            formatHealth(owner.getFloat("healthMax"))));
        result.add(Component.translatable("mcfriend.tooltip.task", owner.getString("task")));
        result.add(Component.translatable("mcfriend.tooltip.satiety", owner.getInt("satiety")));
        result.add(Component.translatable("mcfriend.tooltip.energy", owner.getInt("energy")));
        lastShown = result.stream().map(Component::getString).toList();
        return result;
    }

    public static List<String> lastShown() {
        return lastShown;
    }

    public static boolean guestPayload(CompoundTag snapshot) {
        if (snapshot == null || snapshot.isEmpty()) {
            return false;
        }
        for (String key : snapshot.getAllKeys()) {
            if (!GUEST_KEYS.contains(key)) {
                return false;
            }
        }
        return snapshot.hasUUID("entity") && snapshot.contains("name") && snapshot.contains("state")
            && !snapshot.contains("owner") && !snapshot.contains("viewer");
    }

    /**
     * #161 is still open: Borya has no stored owner UUID, and {@code HomeMemory.player()} follows
     * whoever is nearest. A second online player makes that binding unreliable, so details stay off.
     */
    public static boolean reliableOwner(ServerPlayer viewer) {
        MinecraftServer server = viewer.getServer();
        if (server == null || viewer.isSpectator() || !viewer.isAlive()) {
            return false;
        }
        ServerPlayer only = null;
        int count = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            count++;
            only = player;
            if (count > 1) {
                return false;
            }
        }
        return count == 1 && only != null && only.getUUID().equals(viewer.getUUID());
    }

    private static String stateKey(BoryaEntity who) {
        if (who.perished()) {
            return "mcfriend.tooltip.unconscious";
        }
        if (who.inFaint()) {
            return "mcfriend.tooltip.fainted";
        }
        if (who.isSleeping()) {
            return "mcfriend.tooltip.sleeping";
        }
        return "mcfriend.tooltip.companion";
    }

    private static int percent(BoryaEntity who, String meter) {
        Meter value = who.meters().get(meter);
        if (value == null || value.max() <= 0.0) {
            return 0;
        }
        return Math.max(0, Math.min(100, (int) Math.round(value.value() * 100.0 / value.max())));
    }

    private static String formatHealth(float value) {
        return String.format(Locale.ROOT, "%.0f", value);
    }
}
