package net.donila.friend.story;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/** StoryHost 1.0. No dependency on a loader, game UI, account, or installed kit. */
public final class StoryHost {
    public enum Kind {
        USERKIT("UserKit"), DEVKIT("DevKit");

        private final String title;
        Kind(String title) { this.title = title; }
        public String title() { return title; }
    }

    public record HostInfo(int major, int minor, Set<String> capabilities) {
        public HostInfo {
            capabilities = Set.copyOf(capabilities);
        }

        public boolean supports(Descriptor addon) {
            return major == addon.hostMajor() && minor >= addon.minMinor()
                    && capabilities.containsAll(addon.requiredCapabilities());
        }
    }

    public record Descriptor(Kind kind, String addonVersion, String engineVersion, int hostMajor,
                             int minMinor, Set<String> requiredCapabilities) {
        public Descriptor {
            Objects.requireNonNull(kind);
            if (addonVersion.isBlank() || engineVersion.isBlank() || hostMajor < 1 || minMinor < 0) {
                throw new IllegalArgumentException("Invalid story add-on descriptor");
            }
            requiredCapabilities = Set.copyOf(requiredCapabilities);
        }
    }

    /** The kit supplies its translation key. The platform owns screens and their lifetime. */
    public record Menu(String descriptionKey) {
        public Menu {
            if (descriptionKey.isBlank()) throw new IllegalArgumentException("Missing story menu description");
        }
    }

    public record Registration(Descriptor descriptor, Menu menu) {}

    private static final HostInfo HOST = new HostInfo(1, 0, Set.of("stories.menu"));
    private static final Registry KITS = new Registry();

    public static HostInfo describe() { return HOST; }

    /** Called by kit constructors, which may run in parallel. Do not initialize a kit here. */
    public static void offer(Descriptor descriptor, Supplier<Menu> menu) {
        KITS.offer(descriptor, menu);
    }

    /** Called by the host adapter once all mod constructors have returned. */
    static void finish() { KITS.finish(); }

    public static Optional<Registration> active() { return KITS.active(); }

    static final class Registry {
        private record Offer(Descriptor descriptor, Supplier<Menu> menu) {}
        private final List<Offer> candidates = new ArrayList<>();
        private boolean closed;
        private volatile Registration registration;

        synchronized void offer(Descriptor descriptor, Supplier<Menu> menu) {
            if (closed) throw new IllegalStateException("StoryHost registration is closed");
            candidates.add(new Offer(Objects.requireNonNull(descriptor), Objects.requireNonNull(menu)));
        }

        synchronized void finish() {
            if (closed) throw new IllegalStateException("StoryHost already initialized");
            closed = true;
            if (candidates.isEmpty()) return;
            try {
                if (candidates.size() > 1) {
                    var names = candidates.stream().map(Offer::descriptor)
                            .map(d -> d.kind().title() + " " + d.addonVersion()).sorted().toList();
                    throw new IllegalStateException("addon_conflict: " + String.join(", ", names)
                            + ". Keep only one story add-on. DevKit includes UserKit.");
                }
                Offer offer = candidates.get(0);
                Descriptor descriptor = offer.descriptor();
                if (!HOST.supports(descriptor)) {
                    throw new IllegalStateException("host_incompatible: " + descriptor + " requires a different StoryHost. Installed: " + HOST);
                }
                // No menu is visible until the factory has completed successfully.
                Menu menu = Objects.requireNonNull(offer.menu().get(), "Missing story menu");
                registration = new Registration(descriptor, menu);
            } finally {
                candidates.clear();
            }
        }

        Optional<Registration> active() { return Optional.ofNullable(registration); }
    }

    private StoryHost() {}
}
