package net.donila.friend.mind;

import java.util.UUID;
import net.donila.friend.entity.CompanionAi;
import net.donila.friend.perception.Descriptions;
import net.donila.friend.perception.Eyes;
import net.minecraft.server.MinecraftServer;

/** One Friend entity, one outstanding sighting, one original listener. Server thread only. */
public final class Observation {
    private final Mind mind = new Mind();
    private Object session;
    private Llm.Settings provider;
    private Mind.Reply pending;
    private int expires;

    public boolean available(MinecraftServer server) {
        return pending == null && !mind.isThinking() && CompanionAi.enabled(server);
    }

    public String notice(MinecraftServer server, UUID listener, String name, Eyes.Sighting seen,
                         boolean bright, boolean english) {
        session = CompanionAi.session(server);
        if (session == null) return null;
        provider = Settings.get().forRequest();
        if (mind.askFor(listener, name, null, Prompt.noticed(seen, bright, english), english)) return null;
        return english ? "Hey, look — " + Descriptions.of(seen.block(), true) + ". What is this?"
            : "Слушай, тут " + Descriptions.of(seen.block()) + ". Что это?";
    }

    public Mind.Reply poll(MinecraftServer server, int tick) {
        if (pending == null) {
            pending = mind.takeReply();
            expires = tick + 1200;
        }
        if (pending != null && (tick >= expires || session == null || session != CompanionAi.session(server)
                || !provider.matches(Settings.get().forRequest()))) delivered();
        return pending;
    }

    public void delivered() {
        pending = null;
        provider = null;
        session = null;
    }
}
