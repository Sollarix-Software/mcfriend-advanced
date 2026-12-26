package net.donila.friend.tooltip;

import com.mojang.authlib.GameProfile;
import java.util.Objects;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.meter.Meters;
import net.donila.friend.module.FriendModules;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

public final class TooltipServerAcceptance implements ModInitializer {
    private BoryaEntity borya;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            String scenario = scenario();
            boolean jade = FabricLoader.getInstance().isModLoaded("jade");
            boolean wthit = FabricLoader.getInstance().isModLoaded("wthit");
            if ("jade".equals(scenario) && (!jade || wthit)
                    || "wthit".equals(scenario) && (!wthit || jade)
                    || "absent".equals(scenario) && (jade || wthit)) {
                throw new IllegalStateException("Unexpected tooltip mods for " + scenario + ": jade=" + jade + " wthit=" + wthit);
            }
        });
        ServerPlayConnectionEvents.JOIN.register((listener, sender, server) -> {
            ServerPlayer player = listener.player;
            ServerLevel level = player.serverLevel();
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
            player.teleportTo(level, 0.5, y, 0.5, 0.0F, 0.0F);
            this.borya = spawn(level, y);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
            dispatcher.register(Commands.literal("tooltip_acceptance_finish").executes(context -> {
                try {
                    verify(context.getSource().getPlayerOrException());
                    McFriend.LOGGER.info("CI_TOOLTIP_SERVER_OK");
                    return 1;
                } catch (Exception error) {
                    McFriend.LOGGER.error("CI_TOOLTIP_FAILED", error);
                    return 0;
                }
            }))
        );
    }

    private void verify(ServerPlayer owner) {
        BoryaEntity who = Objects.requireNonNull(this.borya, "Borya missing");
        who.meters().set(Meters.SATIETY, 4.2);
        who.meters().set(Meters.ENERGY, 6.0);
        who.setHealth(11.0F);
        who.bag().setItem(0, new ItemStack(Items.DIAMOND, 17));

        CompoundTag ownerData = new CompoundTag();
        CompanionTooltip.write(ownerData, who, owner, integration());
        CompoundTag ownerSnap = ownerData.getCompound(CompanionTooltip.SNAPSHOT_TAG);
        require(ownerSnap.contains("owner"), "owner snapshot missing details");
        require(ownerSnap.getCompound("owner").getFloat("health") == 11.0F, "owner health");
        require(ownerSnap.getCompound("owner").getInt("satiety") == 42, "owner satiety");
        require(!ownerData.toString().contains("diamond"), "inventory leaked");
        require(CompanionTooltip.lines(ownerData, who, owner).size() >= 5, "owner lines missing");

        ServerPlayer guest = new ServerPlayer(owner.server, owner.serverLevel(),
            new GameProfile(UUID.randomUUID(), "TooltipGuest"), ClientInformation.createDefault());
        guest.moveTo(owner.getX(), owner.getY(), owner.getZ(), 0.0F, 0.0F);
        CompoundTag guestData = new CompoundTag();
        CompanionTooltip.write(guestData, who, guest, integration());
        CompoundTag guestSnap = guestData.getCompound(CompanionTooltip.SNAPSHOT_TAG);
        require(CompanionTooltip.guestPayload(guestSnap), "guest payload has owner fields: " + guestSnap);
        require(CompanionTooltip.lines(guestData, who, guest).size() <= 2, "guest lines leaked details");
        require(!guestData.toString().contains("satiety") && !guestData.toString().contains("health"),
            "guest nbt leaked meters");

        who.setHealth(7.0F);
        CompoundTag changed = new CompoundTag();
        CompanionTooltip.write(changed, who, owner, integration());
        require(changed.getCompound(CompanionTooltip.SNAPSHOT_TAG).getCompound("owner").getFloat("health") == 7.0F,
            "state change missing");

        String toggle = integration();
        if (!"absent".equals(scenario())) {
            FriendModules.setOption(toggle, false);
            CompoundTag hidden = new CompoundTag();
            CompanionTooltip.write(hidden, who, owner, toggle);
            require(!hidden.contains(CompanionTooltip.SNAPSHOT_TAG), "disabled integration still wrote data");
            FriendModules.setOption(toggle, true);
        }
    }

    private static BoryaEntity spawn(ServerLevel level, int y) {
        BoryaEntity borya = Objects.requireNonNull(ModEntities.BORYA.create(level));
        borya.moveTo(0.5, y, 3.5, 180.0F, 0.0F);
        borya.setNoAi(true);
        borya.setNoGravity(true);
        borya.setCustomName(Component.literal("TooltipBorya"));
        borya.setCustomNameVisible(true);
        borya.setPersistenceRequired();
        level.addFreshEntity(borya);
        return borya;
    }

    private static String scenario() {
        String value = System.getenv("TOOLTIP_CASE");
        return value == null || value.isBlank() ? "absent" : value;
    }

    private static String integration() {
        return "wthit".equals(scenario()) ? CompanionTooltip.WTHIT : CompanionTooltip.JADE;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
