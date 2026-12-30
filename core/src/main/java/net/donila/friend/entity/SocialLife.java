package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Long-term facts about one companion. Never use affinity as authorization. */
public final class SocialLife {
    public static final long DAY = 24000L;
    public static final int CAPACITY = 256;
    static final int MAX_CONTACTS = 512;
    static final int DAILY_GAIN = 15;

    public enum Trait {
        BRAVE, TIMID, CURIOUS, LAZY, HUNGRY, COLLECTOR, CARING, PLAYFUL, HOMEBODY,
        EXPLORER, ANGLER, SENSITIVE, OUTGOING, SHY, COMPETITIVE;

        boolean conflicts(Trait other) {
            if (other == null) return false;
            if (ordinal() > other.ordinal()) return other.conflicts(this);
            return this == other || this == BRAVE && other == TIMID
                || this == HOMEBODY && other == EXPLORER || this == OUTGOING && other == SHY;
        }
    }

    public static final class Contact {
        String name = "";
        int points;
        long day = -1;
        int gain;
        long seen = -1;
        long lastRescue = -1;
        // Short-lived interaction delays belong to this player, not the entire household.
        long nextTalk;
        long nextPet;
        boolean companion;

        public int points() { return points; }

        void update(int delta, boolean rescue, long today) {
            if (day != today) {
                day = today;
                gain = 0;
            }
            if (rescue) {
                if (today == lastRescue) return;
                lastRescue = today;
            } else if (delta > 0) {
                delta = Math.min(delta, DAILY_GAIN - gain);
                gain += delta;
            }
            points = clamp(points + delta, -100, 100);
        }

        public int level() {
            return points < -20 ? 0 : points < 10 ? 1 : points < 30 ? 2 : points < 55 ? 3 : points < 80 ? 4 : 5;
        }
    }

    public static final class Memory {
        final long id;
        final long time;
        final String event;
        final String detail;
        final UUID participant;
        final List<UUID> participants = new ArrayList<>();
        String winners = "";
        final String place;
        final long position;
        boolean pinned;

        Memory(long id, long time, String event, String detail, UUID participant, String place, long position) {
            this.id = id;
            this.time = time;
            this.event = event;
            this.detail = detail;
            this.participant = participant;
            this.place = place;
            this.position = position;
        }

        public boolean visible(UUID viewer, boolean owner) {
            return owner || viewer != null && (viewer.equals(participant) || participants.contains(viewer));
        }

        void include(UUID actor) {
            if (actor != null && participants.size() < 8 && !actor.equals(participant)
                    && !participants.contains(actor)) participants.add(actor);
        }

        boolean permanent() {
            return pinned || event.startsWith("first_") || event.equals("anniversary");
        }
    }

    final Trait[] traits = new Trait[3];
    final Map<UUID, Contact> contacts = new LinkedHashMap<>();
    final List<Memory> album = new ArrayList<>();
    final int[] experience = new int[Trait.values().length];
    long nextId = 1;
    long firstDay = -1;
    long lastChange = -1;
    long lastLesson = -1;
    long lastMilestone;
    long lastScare = -DAY;
    int dream;
    long dreamDay = -1;
    long restedDay = -1;
    boolean soothed;
    UUID dreamFriend;
    int favourite;

    public void start(UUID companion, long today) {
        if (traits[0] != null) return;
        Random rng = new Random(companion.getMostSignificantBits() ^ companion.getLeastSignificantBits());
        List<Trait> pool = new ArrayList<>(Arrays.asList(Trait.values()));
        Collections.shuffle(pool, rng);
        int index = 0;
        for (Trait t : pool) {
            if (!t.conflicts(traits[0]) && !t.conflicts(traits[1])) traits[index++] = t;
            if (index == traits.length) break;
        }
        favourite = rng.nextInt(4);
        firstDay = today;
        lastChange = today;
    }

    public boolean has(Trait trait) {
        return traits[0] == trait || traits[1] == trait || traits[2] == trait;
    }

    /** Repeated actions on a single day cannot replace a trait. Only the secondary trait changes. */
    public void practice(Trait trait, long day) {
        if (trait == null || has(trait) || trait.conflicts(traits[0]) || trait.conflicts(traits[1])
                || day <= lastLesson) return;
        lastLesson = day;
        if (++experience[trait.ordinal()] >= 5 && day - lastChange >= 7) {
            traits[2] = trait;
            lastChange = day;
            Arrays.fill(experience, 0);
        }
    }

    public Contact contact(UUID id) { return contacts.get(id); }

    public Contact encounter(UUID id, String name, boolean companion, long now) {
        Contact contact = contacts.get(id);
        if (contact == null) {
            if (contacts.size() >= MAX_CONTACTS) {
                UUID oldest = Collections.min(contacts.entrySet(),
                    (a, b) -> Long.compare(a.getValue().seen, b.getValue().seen)).getKey();
                contacts.remove(oldest);
            }
            contact = new Contact();
            contacts.put(id, contact);
        }
        if (!name.isEmpty()) contact.name = shortText(name, 40);
        contact.seen = now;
        contact.companion = companion;
        return contact;
    }

    public void change(UUID actor, String event, long time) {
        Contact c = contacts.get(actor);
        if (c == null) return;
        int amount;
        switch (event) {
            case "feed": amount = 3; break;
            case "gift": amount = 4; break;
            case "game": case "win": case "comfort": amount = 5; break;
            case "protect": amount = 6; break;
            case "rescue": amount = 10; break;
            case "hit": amount = -2; break;
            case "attack": amount = -15; break;
            case "loss": amount = -8; break;
            case "meeting": case "peace": amount = 3; break;
            case "pet": case "talk": amount = 1; break;
            default: return;
        }
        c.update(amount, event.equals("rescue"), time / DAY);
    }

    public List<Memory> memories() { return Collections.unmodifiableList(album); }

    public boolean remembers(String event) {
        for (Memory m : album) if (m.event.equals(event)) return true;
        return false;
    }

    public boolean remember(long time, String event, String detail, UUID actor, String dimension, long position) {
        boolean milestone = event.startsWith("first_");
        for (int i = album.size() - 1; i >= 0; i--) {
            Memory m = album.get(i);
            if (!milestone && time - m.time >= DAY) break;
            if (m.event.equals(event) && (milestone || java.util.Objects.equals(m.participant, actor)
                    && (!event.equals("meeting") || m.detail.equals(detail)))) return false;
        }
        return append(time, event, detail, actor, dimension, position) != null;
    }

    /** Each completed round has its own audience, even with the same host and score. */
    void rememberRound(long time, List<UUID> players, String title, String winners, boolean won,
                       boolean tournament, String dimension, long position) {
        if (players.isEmpty()) return;
        String event = tournament && !remembers("first_tournament") ? "first_tournament" : won ? "win" : "game";
        Memory result = append(time, event, title, players.get(0), dimension, position);
        if (result == null) return;
        for (UUID id : players) result.include(id);
        result.winners = shortText(winners, 128);
    }

    private Memory append(long time, String event, String detail, UUID actor, String dimension, long position) {
        if (album.size() >= CAPACITY) {
            int remove = 0;
            while (remove < album.size() && album.get(remove).permanent()) remove++;
            if (remove == album.size()) return null;
            album.remove(remove);
        }
        Memory entry = new Memory(nextId++, time, event, shortText(detail, 64), actor, dimension, position);
        album.add(entry);
        return entry;
    }

    public boolean pin(long id) {
        int count = 0;
        Memory found = null;
        for (Memory m : album) {
            if (m.id == id) found = m;
            if (m.pinned) count++;
        }
        if (found == null || !found.pinned && count >= CAPACITY / 2) return false;
        found.pinned = !found.pinned;
        return true;
    }

    public static String shortText(String s, int max) {
        if (s == null) return "";
        return s.substring(0, s.offsetByCodePoints(0, Math.min(max, s.codePointCount(0, s.length()))));
    }

    static int clamp(int n, int min, int max) { return Math.min(max, Math.max(min, n)); }
}
