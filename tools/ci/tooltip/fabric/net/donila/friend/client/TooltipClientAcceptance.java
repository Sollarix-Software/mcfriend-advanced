package net.donila.friend.client;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.tooltip.CompanionTooltip;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class TooltipClientAcceptance implements ClientModInitializer {
    private int tick;
    private boolean looked;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            return;
        }
        if (client.screen != null) {
            client.setScreen(null);
        }
        List<BoryaEntity> nearby = client.level.getEntitiesOfClass(BoryaEntity.class, client.player.getBoundingBox().inflate(32));
        BoryaEntity borya = nearby.stream().filter(entity -> "TooltipBorya".equals(entity.getName().getString())).findFirst().orElse(null);
        if (borya == null) {
            return;
        }
        try {
            ++this.tick;
            lookAt(client, borya);
            String scenario = scenario();
            boolean jade = FabricLoader.getInstance().isModLoaded("jade");
            boolean wthit = FabricLoader.getInstance().isModLoaded("wthit");
            if (this.tick == 80) {
                if ("absent".equals(scenario)) {
                    require(!jade && !wthit, "tooltip mod present in absent scenario");
                    client.player.connection.sendCommand("tooltip_acceptance_finish");
                } else {
                    require("jade".equals(scenario) ? jade && !wthit : wthit && !jade, "wrong tooltip mod");
                }
            }
            if (!"absent".equals(scenario) && this.tick >= 80) {
                List<String> shown = CompanionTooltip.lastShown();
                if (shown.stream().anyMatch(line -> line.contains("TooltipBorya") || line.contains("Companion") || line.contains("Health"))) {
                    this.looked = true;
                }
                if (this.tick == 160) {
                    require(this.looked, "client tooltip never appeared: " + shown);
                    client.player.connection.sendCommand("tooltip_acceptance_finish");
                }
            }
            if (this.tick == ("absent".equals(scenario) ? 110 : 190)) {
                McFriend.LOGGER.info("CI_TOOLTIP_CLIENT_OK");
                client.stop();
            }
        } catch (Exception error) {
            McFriend.LOGGER.error("CI_TOOLTIP_FAILED", error);
            client.stop();
        }
    }

    private static void lookAt(Minecraft client, BoryaEntity borya) {
        Vec3 eyes = client.player.getEyePosition();
        Vec3 target = borya.getEyePosition();
        double dx = target.x - eyes.x;
        double dy = target.y - eyes.y;
        double dz = target.z - eyes.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
        client.player.setYRot(yaw);
        client.player.setXRot(pitch);
        client.player.yRotO = yaw;
        client.player.xRotO = pitch;
    }

    private static String scenario() {
        String value = System.getenv("TOOLTIP_CASE");
        return value == null || value.isBlank() ? "absent" : value;
    }

    private static void require(boolean condition, String reason) {
        if (!condition) {
            throw new IllegalStateException(reason);
        }
    }
}
