package net.donila.friend.entity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.donila.friend.box.HomeStorage;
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
        require(registry.story == 0, "ordinary world inherited a story");
        registry.story = 4;
        snapshot = CompanionTags.save(registry, new CompoundTag());
        var file = folder.resolve("mcfriend_companions.dat");
        var root = new CompoundTag();
        root.put("data", snapshot);
        NbtIo.writeCompressed(root, file);
        var loaded = NbtIo.readCompressed(file, NbtAccounter.create(1L << 20));
        var reopened = new CompanionRegistry();
        CompanionTags.read(reopened, (CompoundTag)loaded.get("data"));
        require(reopened.story == 4, "lost permanent story lock");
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

    public static void main(String[] args) throws Exception {
        var folder = Files.createTempDirectory(Path.of(args[0]), "world-");
        try {
            net.donila.friend.module.impostor.ImpostorAcceptance.verify();
            ownership(folder);
            settings();
            System.out.println("CI_WORLD_SAVE_OK");
        } finally {
            Files.deleteIfExists(folder.resolve("mcfriend_companions.dat"));
            Files.delete(folder);
        }
    }
}
