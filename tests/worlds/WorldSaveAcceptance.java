package net.donila.friend.entity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.platform.CompanionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

/** Reopen pre-port NBT using the actual compiled mod and this game's NBT implementation. */
public final class WorldSaveAcceptance {
    private static final UUID PLAYER = UUID.fromString("12345678-9abc-4def-8123-456789abcdef");
    private static final UUID BORYA = UUID.fromString("9abc1234-5678-4123-8abc-123456789abc");

    private static void require(boolean valid, String field) {
        if (!valid) throw new AssertionError("Lost world data: " + field);
    }

    // The historical UUID representation is four signed integers, independent of the current codec.
    private static void putId(CompoundTag tag, String key, UUID id) {
        long high = id.getMostSignificantBits(), low = id.getLeastSignificantBits();
        tag.putIntArray(key, new int[] {(int)(high >>> 32), (int)high, (int)(low >>> 32), (int)low});
    }

    private static void ownership(Path folder) throws Exception {
        var registry = new CompanionRegistry();
        registry.create(CompanionMode.Choice.EXISTING, true, true);
        require(!registry.personal(), "existing shared world on a personal server");
        var data = new CompoundTag();
        CompanionTags.read(registry, data);
        require(!registry.personal(), "pre-registry world");
        var owners = new CompoundTag();
        putId(owners, PLAYER.toString(), BORYA);
        data.put("Owners", owners);
        CompanionTags.read(registry, data);
        require(registry.personal() && PLAYER.equals(registry.ownerOf(BORYA)), "owners without a mode");
        data.putBoolean("Personal", false);
        CompanionTags.read(registry, data);
        require(!registry.personal() && !registry.registered(BORYA), "explicit shared mode");

        data = new CompoundTag();
        data.putBoolean("Personal", true);
        putId(data, "LegacyEntity", BORYA);
        CompanionTags.read(registry, data);
        require(registry.pendingLegacy() && !registry.maySpawn(PLAYER, () -> false), "pending legacy entity");
        require(registry.assignLegacy(PLAYER), "claim");
        require(!registry.register(new UUID(1, 2), BORYA), "duplicate ownership");
        data.put("Owners", owners);
        putId(data, "LegacyOwner", PLAYER);
        var snapshot = CompanionTags.save(registry, new CompoundTag());
        require(snapshot.equals(data), "owner and UUID encoding");
        var file = folder.resolve("mcfriend_companions.dat");
        var root = new CompoundTag();
        root.put("data", snapshot);
        NbtIo.writeCompressed(root, file);
        var loaded = NbtIo.readCompressed(file, NbtAccounter.create(1L << 20));
        var reopened = new CompanionRegistry();
        CompanionTags.read(reopened, (CompoundTag)loaded.get("data"));
        require(PLAYER.equals(reopened.legacyOwner()) && BORYA.equals(reopened.legacyEntity())
                && BORYA.equals(reopened.entity(PLAYER)) && !reopened.maySpawn(PLAYER, () -> false),
                "companion after restart");
    }

    private static void settings() throws Exception {
        var load = AiStorage.class.getDeclaredMethod("load", CompoundTag.class);
        load.setAccessible(true);
        for (boolean enabled : new boolean[] {true, false}) {
            var old = new CompoundTag();
            old.putBoolean("Enabled", enabled);
            var ai = (CompanionAi)load.invoke(null, old);
            require(ai.enabled == enabled && old.equals(ai.save(new CompoundTag())), "world AI setting");
        }
        var read = HomeStorage.class.getDeclaredMethod("loadRules", CompoundTag.class);
        var write = HomeStorage.class.getDeclaredMethod("saveRules", CompoundTag.class);
        read.setAccessible(true);
        write.setAccessible(true);
        var rule = new CompoundTag();
        rule.putLong("Pos", -2199023030205L);
        putId(rule, "Owner", PLAYER);
        rule.putBoolean("Allow", false);
        var rows = new ListTag();
        rows.add(rule);
        var old = new CompoundTag();
        old.put("Rules", rows);
        Object storage = read.invoke(null, old);
        require(old.equals(write.invoke(storage, new CompoundTag())), "owner's denied storage");
    }

    private static void friendship(Path folder) throws Exception {
        CompanionLife before = new CompanionLife();
        CompanionTag tag = new CompanionTag();
        before.read(tag);
        before.write(tag);
        require(tag.isEmpty(), "uninitialized pre-friendship entity");
        before.story.start(BORYA, 42);
        before.story.encounter(PLAYER, "Player", false, 50);
        before.story.change(PLAYER, "gift", 50);
        before.story.encounter(BORYA, "Friend", true, 55);
        before.story.change(BORYA, "meeting", 55);
        before.story.remember(55, "meeting", "Friend", PLAYER, "minecraft:overworld", -17);
        require(before.story.pin(1), "pin before saving");
        UUID spectator = UUID.fromString("abcdef01-4567-4123-8abc-123456789abc");
        before.story.memories().get(0).include(spectator);
        before.story.rememberRound(56, java.util.List.of(PLAYER), "tag", "Alex", false, false, "home", 3);
        before.story.rememberRound(57, java.util.List.of(PLAYER, spectator), "tag", "Sam", false, false, "home", 4);
        before.story.soothed = true;
        before.story.dreamFriend = PLAYER;
        before.story.dream = 5;
        before.asleep = true;
        CompanionTag room = new CompanionTag();
        room.putString("Dimension", "minecraft:overworld");
        room.putLong("Bed", 17);
        room.putLong("Personal", 22);
        room.putLong("Supplies", 24);
        room.putBoolean("Decorating", true);
        room.putLong("Keepsakes", 8L);
        room.putInt("Comfort", 4);
        before.room.read(room);
        before.write(tag);
        room.putUuid("Companion", BORYA);
        tag.putChildren("Rooms", java.util.List.of(room));
        var household = new SharedHousehold();
        household.initialize(PLAYER);
        require(household.trust(PLAYER, BORYA, "Alex"), "trust");
        SharedAccess.write(household, tag);
        var path = folder.resolve("friendship.dat");
        NbtIo.writeCompressed(tag.value(), path);
        CompanionTag data = new CompanionTag(NbtIo.readCompressed(path, NbtAccounter.create(1L << 20)));
        CompanionLife after = new CompanionLife();
        after.read(data);
        require(java.util.Arrays.equals(before.story.traits, after.story.traits), "stable personality");
        require(after.story.contact(PLAYER).points() == 4 && after.story.contact(BORYA).companion
            && after.story.contact(BORYA).points() == 3, "separate relationships");
        var first = after.story.memories().get(0);
        require(first.pinned && first.position == -17 && !first.visible(BORYA, false)
            && first.visible(PLAYER, false) && first.visible(spectator, false), "album privacy, position and pin");
        var rounds = after.story.memories();
        require(rounds.size() == 3 && !rounds.get(1).visible(spectator, false) && rounds.get(2).visible(spectator, false)
            && rounds.get(1).winners.equals("Alex") && rounds.get(2).winners.equals("Sam"), "same-day rematch results");
        require(after.asleep && after.story.soothed && PLAYER.equals(after.story.dreamFriend), "interrupted dream");
        require(after.room.bed() == 17 && after.room.comfort == 4, "room");
        var saved = new CompanionTag();
        after.write(saved);
        require(data.child("CompanionLife").value().equals(saved.child("CompanionLife").value()), "entity round trip");
        require(!after.room.take(24, 3) && after.room.take(22, 3) && !after.room.take(22, 3),
            "one removal from the right chest");
        var claims = new RoomClaims();
        claims.read(data);
        claims.write(saved);
        claims = new RoomClaims();
        claims.read(saved);
        for (long pos : new long[] {17, 22, 24}) {
            require(claims.occupied(PLAYER, "minecraft:overworld", java.util.Set.of(pos))
                && !claims.occupied(BORYA, "minecraft:overworld", java.util.Set.of(pos))
                && !claims.occupied(PLAYER, "minecraft:the_nether", java.util.Set.of(pos)), "unloaded room");
        }
        var restored = new SharedHousehold();
        SharedAccess.read(restored, data);
        require(restored.manager(PLAYER) && restored.orders(BORYA) && !restored.manager(BORYA), "shared access");
    }

    public static void main(String[] args) throws Exception {
        var folder = Files.createTempDirectory(Path.of(args[0]), "world-");
        try {
            ownership(folder);
            settings();
            friendship(folder);
            System.out.println("CI_WORLD_SAVE_OK");
        } finally {
            Files.deleteIfExists(folder.resolve("mcfriend_companions.dat"));
            Files.deleteIfExists(folder.resolve("friendship.dat"));
            Files.delete(folder);
        }
    }
}
