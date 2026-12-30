package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.SocialLife.Contact;
import net.donila.friend.entity.SocialLife.Memory;
import net.donila.friend.entity.SocialLife.Trait;
import net.donila.friend.platform.CompanionTag;

/** NBT boundary. An old world starts collecting memories on its first live tick. */
final class CompanionLife {
    final SocialLife story = new SocialLife();
    final PersonalRoom room = new PersonalRoom();
    final CompanionVisits visits = new CompanionVisits();
    long nextTalk;
    long nextVisit;
    long nextPet;
    long nextRecall;
    boolean asleep;
    boolean sleepingLine;
    UUID lastVisitor;
    long nextJealous;
    long lastPet;
    int strokes;
    long nextProtection;

    void read(CompanionTag root) {
        CompanionTag tag = root.child("CompanionLife");
        if (!tag.contains("Traits")) return;
        List<String> names = tag.strings("Traits");
        if (names.size() != story.traits.length) return;
        Trait[] traits = new Trait[3];
        for (int i = 0; i < traits.length; i++) {
            try {
                traits[i] = Trait.valueOf(names.get(i));
            } catch (IllegalArgumentException unknown) {
                return;
            }
        }
        System.arraycopy(traits, 0, story.traits, 0, traits.length);
        int[] xp = tag.getIntArray("Practice");
        System.arraycopy(xp, 0, story.experience, 0, Math.min(xp.length, story.experience.length));
        story.favourite = SocialLife.clamp(tag.getInt("Favourite"), 0, 3);
        story.firstDay = tag.getLong("FirstDay");
        story.lastChange = tag.getLong("Change");
        story.lastLesson = tag.getLong("Lesson");
        story.lastMilestone = tag.getLong("Milestone");
        story.lastScare = tag.getLong("Scare");
        story.dream = SocialLife.clamp(tag.getInt("Dream"), 0, LivingSocial.DREAMS.length - 1);
        story.dreamDay = tag.getLong("DreamDay");
        story.restedDay = tag.getLong("Rested");
        story.dreamFriend = tag.uuid("DreamFriend");
        story.soothed = tag.getBoolean("Soothed");
        asleep = tag.getBoolean("Asleep");
        room.read(tag.child("Room"));
        story.contacts.clear();
        for (CompanionTag n : tag.children("Contacts")) {
            UUID id = n.uuid("Id");
            if (id == null) continue;
            Contact c = story.encounter(id, n.getString("Name"), n.getBoolean("Companion"), n.getLong("Seen"));
            c.points = SocialLife.clamp(n.getInt("Points"), -100, 100);
            c.day = n.getLong("Day");
            c.gain = SocialLife.clamp(n.getInt("Gain"), 0, SocialLife.DAILY_GAIN);
            c.lastRescue = n.getLong("Rescue");
            if (story.contacts.size() >= SocialLife.MAX_CONTACTS) break;
        }
        story.album.clear();
        for (CompanionTag n : tag.children("Album")) {
            Memory m = new Memory(n.getLong("Id"), n.getLong("Time"), n.getString("Event"),
                SocialLife.shortText(n.getString("Detail"), 64), n.uuid("Actor"), n.getString("Place"), n.getLong("Pos"));
            m.pinned = n.getBoolean("Pinned");
            for (CompanionTag member : n.children("Members")) m.include(member.uuid("Player"));
            m.winners = SocialLife.shortText(n.getString("Winners"), 128);
            story.album.add(m);
            story.nextId = Math.max(story.nextId, m.id + 1);
            if (story.album.size() >= SocialLife.CAPACITY) break;
        }
    }

    void write(CompanionTag root) {
        if (story.traits[0] == null) return;
        CompanionTag tag = new CompanionTag();
        List<String> traits = new ArrayList<>();
        for (Trait t : story.traits) traits.add(t.name());
        tag.putStrings("Traits", traits);
        tag.putIntArray("Practice", story.experience);
        tag.putInt("Favourite", story.favourite);
        tag.putLong("FirstDay", story.firstDay);
        tag.putLong("Change", story.lastChange);
        tag.putLong("Lesson", story.lastLesson);
        tag.putLong("Milestone", story.lastMilestone);
        tag.putLong("Scare", story.lastScare);
        tag.putInt("Dream", story.dream);
        tag.putLong("DreamDay", story.dreamDay);
        tag.putLong("Rested", story.restedDay);
        if (story.dreamFriend != null) tag.putUuid("DreamFriend", story.dreamFriend);
        tag.putBoolean("Soothed", story.soothed);
        tag.putBoolean("Asleep", asleep);
        tag.put("Room", room.write());
        List<CompanionTag> contacts = new ArrayList<>();
        story.contacts.forEach((id, c) -> {
            CompanionTag n = new CompanionTag();
            n.putUuid("Id", id);
            n.putString("Name", c.name);
            n.putBoolean("Companion", c.companion);
            n.putLong("Seen", c.seen);
            n.putInt("Points", c.points);
            n.putLong("Day", c.day);
            n.putInt("Gain", c.gain);
            n.putLong("Rescue", c.lastRescue);
            contacts.add(n);
        });
        tag.putChildren("Contacts", contacts);
        List<CompanionTag> memories = new ArrayList<>();
        for (Memory m : story.album) {
            CompanionTag n = new CompanionTag();
            n.putLong("Id", m.id);
            n.putLong("Time", m.time);
            n.putString("Event", m.event);
            n.putString("Detail", m.detail);
            if (m.participant != null) n.putUuid("Actor", m.participant);
            n.putString("Place", m.place);
            n.putLong("Pos", m.position);
            n.putBoolean("Pinned", m.pinned);
            if (!m.winners.isEmpty()) n.putString("Winners", m.winners);
            if (!m.participants.isEmpty()) {
                List<CompanionTag> members = new ArrayList<>();
                for (UUID actor : m.participants) {
                    CompanionTag member = new CompanionTag();
                    member.putUuid("Player", actor);
                    members.add(member);
                }
                n.putChildren("Members", members);
            }
            memories.add(n);
        }
        tag.putChildren("Album", memories);
        root.put("CompanionLife", tag);
    }
}
