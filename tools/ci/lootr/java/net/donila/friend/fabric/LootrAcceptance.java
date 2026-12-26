package net.donila.friend.fabric;

import net.donila.friend.McFriend;
import net.donila.friend.entity.ModEntities;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

public final class LootrAcceptance implements ModInitializer {
    @Override public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            String mode = System.getProperty("mcfriend.fixture");
            try {
                var level = server.overworld();
                if (mode.equals("installed")) net.donila.friend.task.PersonalLootTest.run(level);
                else if (ModEntities.BORYA.create(level) == null) throw new IllegalStateException("no companion");
                McFriend.LOGGER.info("CI_LOOTR_OK {}", mode);
            } catch (Throwable ex) {
                McFriend.LOGGER.error("CI_LOOTR_FAILED", ex);
            } finally {
                server.halt(false);
            }
        });
    }
}
