package net.donila.friend.story;

import java.util.Locale;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod.EventBusSubscriber(modid = "mcfriend", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ForgeStories {
    @SubscribeEvent
    public static void register(FMLCommonSetupEvent event) {
        try {
            StoryHost.finish();
        } catch (IllegalStateException failure) {
            LogUtils.getLogger().error("Cannot load story add-ons: {}", failure.getMessage());
            throw failure;
        }
        String selection = StoryHost.active().map(r -> r.descriptor().kind().name().toLowerCase(Locale.ROOT))
                .orElse("base");
        LogUtils.getLogger().info("STORY_HOST_READY {}", selection);
    }

    private ForgeStories() {}
}
