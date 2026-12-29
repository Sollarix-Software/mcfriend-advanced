package net.donila.friend;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.platform.Events;
import net.donila.friend.platform.Network;
import net.donila.friend.platform.Platform;

/** The old numeric protocol assigns IDs by declaration order, including across registration phases. */
public final class RegistrationProbe {
    private RegistrationProbe() {}

    public static void verify() {
        Platform previous = Platform.get();
        ClassLoader loader = RegistrationProbe.class.getClassLoader();
        List<String> channels = new ArrayList<>();
        Set<Class<?>> pending = new HashSet<>();
        Network network = (Network)Proxy.newProxyInstance(loader, new Class<?>[]{Network.class}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "c2s", "s2c" -> {
                    Network.Type<?> type = (Network.Type<?>)args[0];
                    channels.add(method.getName() + " " + type.id());
                    if (method.getName().equals("c2s") && !pending.add(type.message())) {
                        throw new AssertionError("Duplicate server channel " + type.id());
                    }
                }
                case "onServer" -> {
                    if (!pending.remove(args[0]) || args[1] == null) {
                        throw new AssertionError("Unexpected server handler " + args[0]);
                    }
                }
                default -> throw new AssertionError("Unexpected network call " + method);
            }
            return null;
        });
        Events events = (Events)Proxy.newProxyInstance(loader, new Class<?>[]{Events.class},
            (proxy, method, args) -> null);
        Platform platform = (Platform)Proxy.newProxyInstance(loader, new Class<?>[]{Platform.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "network" -> network;
                case "events" -> events;
                default -> throw new AssertionError("Unexpected platform call " + method);
            });
        try {
            Platform.install(platform);
            PacketRegistration.home((request, context) -> {});
            expect("home", channels, pending,
                "s2c mcfriend:table_show", "c2s mcfriend:placed_ask",
                "s2c mcfriend:placed_marks", "s2c mcfriend:home_zones");
            PacketRegistration.afterWindow();
            expect("afterWindow", channels, pending,
                "c2s mcfriend:home_skill_buy", "s2c mcfriend:home_skill_state_v2", "s2c mcfriend:borya_beds");
            PacketRegistration.skills();
            expect("skills", channels, pending,
                "s2c mcfriend:mine_window_open", "s2c mcfriend:skills_snapshot",
                "c2s mcfriend:skill_buy", "c2s mcfriend:skill_show_tier",
                "c2s mcfriend:skill_show_tree", "c2s mcfriend:skill_notice",
                "c2s mcfriend:friendship_buy", "s2c mcfriend:friendship_state",
                "c2s mcfriend:crafting_order", "s2c mcfriend:track");
        } finally {
            Platform.install(previous);
        }
    }

    private static void expect(String phase, List<String> channels, Set<Class<?>> pending, String... expected) {
        if (!channels.equals(List.of(expected))) throw new AssertionError(phase + " registration " + channels);
        if (!pending.isEmpty()) throw new AssertionError(phase + " missing server handlers " + pending);
        channels.clear();
    }
}
