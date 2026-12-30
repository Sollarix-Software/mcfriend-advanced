package net.donila.friend.entity;

import java.util.UUID;

public final class SocialLifeAcceptance {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        UUID owner = new UUID(7, 11), guest = new UUID(3, 5);
        for (int i = 0; i < 2048; i++) {
            SocialLife sample = new SocialLife();
            sample.start(new UUID(10, i), 1);
            for (int x = 0; x < 3; x++) for (int y = x + 1; y < 3; y++)
                check(!sample.traits[x].conflicts(sample.traits[y]), "conflicting traits");
        }
        SocialLife life = new SocialLife();
        life.start(owner, 0);
        life.traits[0] = SocialLife.Trait.BRAVE;
        life.traits[1] = SocialLife.Trait.HOMEBODY;
        life.traits[2] = SocialLife.Trait.SHY;
        for (int n = 0; n < 100; n++) life.practice(SocialLife.Trait.PLAYFUL, 1);
        check(life.experience[SocialLife.Trait.PLAYFUL.ordinal()] == 1, "training cooldown");
        for (int day = 2; day <= 7; day++) life.practice(SocialLife.Trait.PLAYFUL, day);
        check(life.has(SocialLife.Trait.PLAYFUL) && !life.has(SocialLife.Trait.SHY), "learn a secondary trait");
        for (int day = 8; day <= 20; day++) life.practice(SocialLife.Trait.TIMID, day);
        check(!life.has(SocialLife.Trait.TIMID), "respect temperament");
        SocialLife.Contact a = life.encounter(owner, "A", false, 0);
        SocialLife.Contact b = life.encounter(guest, "B", false, 0);
        for (int i = 0; i < 100; i++) life.change(guest, "gift", i);
        check(a.points() == 0 && b.points() == 15 && b.level() == 2, "player isolation and daily cap");
        life.change(guest, "rescue", 500);
        life.change(guest, "rescue", 501);
        check(b.points() == 25, "one independent rescue");
        life.change(guest, "game", SocialLife.DAY);
        check(b.points() == 30 && b.level() == 3, "new day");
        for (int i = 0; i < 10; i++) life.change(guest, "attack", 50000);
        check(b.points() == -100 && b.level() == 0, "hostility bound");
        life.remember(0, "first_fish", "", owner, "home", 4);
        life.remember(0, "game", "tag", guest, "home", 5);
        check(!life.remember(1, "game", "tag", guest, "home", 5), "same participant dedup");
        check(life.remember(1, "game", "tag", owner, "home", 5), "second participant");
        SocialLife.Memory game = life.memories().get(1);
        check(game.visible(guest, false) && game.visible(owner, true)
            && !game.visible(new UUID(0, 0), false) && !game.visible(null, false), "album privacy");
        UUID second = new UUID(6, 9);
        game.include(second);
        game.include(second);
        check(game.visible(second, false) && game.participants.size() == 1, "shared result without duplicate audience");
        life.rememberRound(2, java.util.Arrays.asList(owner, guest), "tag", "B", false, false, "home", 4);
        life.rememberRound(3, java.util.Arrays.asList(owner, second), "snow", "C", false, false, "home", 5);
        life.rememberRound(4, java.util.Arrays.asList(owner, second), "snow", "A", false, false, "home", 5);
        SocialLife.Memory tag = life.memories().get(3), snow = life.memories().get(4), replay = life.memories().get(5);
        check(tag.visible(guest, false) && !tag.visible(second, false) && tag.winners.equals("B")
            && snow.visible(second, false) && !snow.visible(guest, false) && snow.winners.equals("C")
            && replay.id != snow.id && replay.winners.equals("A"), "same-day rounds keep distinct audiences and results");
        for (int i = 0; i < 3; i++)
            life.rememberRound(5 + i, java.util.Collections.singletonList(owner), "fish", "A", true, true, "lake", 6);
        check(life.memories().get(6).event.equals("first_tournament") && life.memories().get(7).event.equals("win")
            && life.memories().get(8).event.equals("win"), "tournament milestone once and all repeat wins");
        check(life.pin(game.id), "pin");
        for (int i = 1; i < 400; i++) life.remember(i * SocialLife.DAY, "game", "tag", guest, "home", 4);
        check(life.memories().size() == 256 && life.memories().contains(game)
            && life.remembers("first_fish"), "keep first and pinned entries");
        check(!life.remember(401 * SocialLife.DAY, "first_fish", "", guest, "lake", 6), "unique milestone");
        check(life.pin(game.id) && !game.pinned && !life.pin(-1), "unpin / invalid");
        int pinned = 0;
        for (SocialLife.Memory m : life.memories()) if (!m.pinned && life.pin(m.id)) pinned++;
        check(pinned == 128 && life.pin(game.id) && !game.pinned, "pin limit leaves room for future history");
        System.out.println("CI_SOCIAL_LIFE_OK");
    }
}
