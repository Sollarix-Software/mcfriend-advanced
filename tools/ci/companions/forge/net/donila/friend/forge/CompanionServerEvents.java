package net.donila.friend.forge;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// ForgeGradle runs from class directories without the packaged MixinConfigs manifest.
@Mod.EventBusSubscriber(modid = "mcfriend")
public final class CompanionServerEvents {
    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent.Post event) {
        net.donila.friend.skills.CompanionServerProbe.tick(event.getServer());
    }
}
