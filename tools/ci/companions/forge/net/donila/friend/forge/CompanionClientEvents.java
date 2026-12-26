package net.donila.friend.forge;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// ForgeGradle runs from class directories without the packaged MixinConfigs manifest.
@Mod.EventBusSubscriber(modid = "mcfriend", value = net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class CompanionClientEvents {
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent.Post event) {
        net.donila.friend.client.CompanionClientProbe.tick(net.minecraft.client.Minecraft.getInstance());
    }
}
