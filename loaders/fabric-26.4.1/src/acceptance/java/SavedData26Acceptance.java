import net.donila.friend.platform.FabricPortEntitySave;
import net.donila.friend.platform.FabricPortStacks;
import net.donila.friend.platform.FabricPortGear;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;
import net.donila.friend.platform.FabricPortSavedData;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.level.storage.SavedDataStorage;

/** Run against Minecraft's disk storage even while other port classes are unfinished. */
public final class SavedData26Acceptance extends FabricPortSavedData {
    private int value;

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("число", value);
        return tag;
    }

    private static SavedData26Acceptance read(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new SavedData26Acceptance();
        data.value = tag.getIntOr("число", -1);
        return data;
    }

    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        try {
            verify(args);
        } finally {
            net.minecraft.util.Util.shutdownExecutors();
        }
    }

    private static void verify(String[] args) throws Exception {
        Bootstrap.bootStrap();
        var registries = net.minecraft.data.registries.VanillaRegistries.createWorldLookup();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(registries).forEach(entry -> entry.apply());
        net.donila.friend.task.Recipe26Acceptance.verify();
        net.donila.friend.client.Model26Acceptance.verify();
        var guiStack = new org.joml.Matrix3x2fStack(8);
        var pose = new net.donila.friend.platform.FabricPortGui.Pose(guiStack);
        pose.translate(4, 7, 9);
        pose.pushPose();
        pose.translate(1, 2, 3);
        pose.mulPose(new org.joml.Quaternionf().rotateZ((float)Math.PI / 2));
        pose.scale(2, 3, 1);
        var point = pose.matrix().transformPosition(new org.joml.Vector3f(2, 1, 0));
        if (point.distance(2, 13, 12) > 0.0001f) throw new AssertionError("GUI transform " + point);
        pose.popPose();
        var restored = pose.matrix().transformPosition(new org.joml.Vector3f());
        if (restored.distance(4, 7, 9) > 0.0001f) throw new AssertionError("GUI stack " + restored);
        System.out.println("CI_GUI_POSE_26_OK");
        if (!net.donila.friend.platform.FabricPortFood.remainder(new ItemStack(Items.MUSHROOM_STEW)).is(Items.BOWL)
                || !net.donila.friend.platform.FabricPortFood.remainder(new ItemStack(Items.BREAD)).isEmpty()
                || net.donila.friend.platform.FabricPortFood.effects(new ItemStack(Items.PUFFERFISH)).stream()
                    .noneMatch(effect -> !effect.getEffect().value().isBeneficial())) {
            throw new AssertionError("food effects and remainders");
        }
        System.out.println("CI_FOOD_26_OK");
        var tickets = new net.donila.friend.platform.FabricPortTickets();
        var chunk = new net.minecraft.world.level.ChunkPos(-1, 2);
        var firstOwner = UUID.randomUUID();
        var secondOwner = UUID.randomUUID();
        if (!tickets.acquire(chunk, 2, firstOwner) || tickets.acquire(chunk, 2, firstOwner)
                || tickets.acquire(chunk, 2, secondOwner) || !tickets.acquire(chunk, 3, firstOwner)
                || tickets.release(chunk, 2, firstOwner) || tickets.release(chunk, 2, firstOwner)
                || !tickets.release(chunk, 3, firstOwner) || !tickets.release(chunk, 2, secondOwner)
                || !tickets.acquire(chunk, 2, firstOwner)) throw new AssertionError("shared ticket ownership");
        System.out.println("CI_TICKETS_26_OK");
        if (net.donila.friend.platform.FabricPortPlayer.catHurt() == null) throw new AssertionError("classic cat hurt sound");
        var reporter = net.minecraft.util.ProblemReporter.DISCARDING;
        var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(reporter, registries);
        out.putInt("Air", 300);
        FabricPortEntitySave.write(out, tag -> {
            tag.putBoolean("Режим", true);
            tag.putString("CompanionScarf", "cyan");
            tag.putInt("Air", 17);
        });
        var root = out.buildResult();
        var input = net.minecraft.world.level.storage.TagValueInput.create(reporter, registries, root);
        var saved = FabricPortEntitySave.read(input);
        if (!saved.getBooleanOr("Режим", false) || !"cyan".equals(saved.getStringOr("CompanionScarf", ""))
                || saved.getIntOr("Air", 0) != 17 || root.getIntOr("Air", 0) != 300
                || !FabricPortEntitySave.read(net.minecraft.world.level.storage.TagValueInput.create(
                        reporter, registries, new CompoundTag())).isEmpty()) {
            throw new AssertionError("entity save isolation");
        }
        var flat = new CompoundTag();
        flat.putString("CompanionScarf", "lime");
        flat.putInt("Мешок", 42);
        var old = FabricPortEntitySave.read(net.minecraft.world.level.storage.TagValueInput.create(
                reporter, registries, flat));
        if (!"lime".equals(old.getStringOr("CompanionScarf", "")) || old.getIntOr("Мешок", 0) != 42) {
            throw new AssertionError("flat 1.21.1 companion data not loaded");
        }
        System.out.println("CI_ENTITY_SAVE_26_OK");
        // Standalone codec test runs without Fabric loader or registry mixins.
        var serializer = net.donila.friend.platform.FabricPortEntityData.COMPOUND;
        net.minecraft.network.syncher.EntityDataSerializers.registerSerializer(serializer);
        int id = net.minecraft.network.syncher.EntityDataSerializers.getSerializedId(serializer);
        UUID owner = UUID.randomUUID();
        var reference = net.minecraft.world.entity.EntityReference.<net.minecraft.world.entity.LivingEntity>of(owner);
        if (!owner.equals(reference.getUUID())) throw new AssertionError("owner reference");
        var face = new CompoundTag();
        face.putString("line", "Привет");
        var snapshot = serializer.copy(face);
        face.putString("line", "Пока");
        var buf = io.netty.buffer.Unpooled.buffer();
        try {
            net.minecraft.network.codec.ByteBufCodecs.COMPOUND_TAG.encode(buf, snapshot);
            if (id < 0 || net.minecraft.network.syncher.EntityDataSerializers.getSerializer(id) != serializer
                    || !"Привет".equals(net.minecraft.network.codec.ByteBufCodecs.COMPOUND_TAG.decode(buf).getStringOr("line", ""))) {
                throw new AssertionError("entity data serializer");
            }
        } finally {
            buf.release();
        }
        System.out.println("CI_ENTITY_DATA_26_OK");
        var prefix = new CompoundTag();
        prefix.putInt("Slot", 12);
        var stored = FabricPortStacks.save(new ItemStack(Items.DIAMOND, 17), registries, prefix);
        var stack = FabricPortStacks.parse(registries, stored).orElseThrow();
        if (!(stored instanceof CompoundTag tag) || tag.getIntOr("Slot", -1) != 12
                || !stack.is(Items.DIAMOND) || stack.getCount() != 17
                || FabricPortStacks.parse(registries, new CompoundTag()).isPresent()) {
            throw new AssertionError("inventory item round trip");
        }
        var armor = FabricPortGear.classify(new ItemStack(Items.IRON_CHESTPLATE));
        if (!(armor instanceof FabricPortGear.ArmorItem chest) || chest.getDefense() != 6.0) {
            throw new AssertionError("iron chestplate defense: " + armor);
        }
        System.out.println("CI_STACK_GEAR_26_OK");
        var dir = Files.createTempDirectory(java.nio.file.Path.of(args[0]), "saved-data-");
        var legacyData = new CompoundTag();
        legacyData.putLong("прожито", 36374L);
        var legacyRoot = new CompoundTag();
        legacyRoot.put("data", legacyData);
        var legacyPath = dir.resolve("mcfriend_skills.dat");
        net.minecraft.nbt.NbtIo.writeCompressed(legacyRoot, legacyPath);
        var original = Files.readAllBytes(legacyPath);
        if (!legacyData.equals(readLegacy(dir, "mcfriend_skills"))
                || !java.util.Arrays.equals(original, Files.readAllBytes(legacyPath))
                || readLegacy(dir, "mcfriend_absent") != null || readLegacy(dir, "../mcfriend_skills") != null) {
            throw new AssertionError("legacy saved data import");
        }
        System.out.println("CI_LEGACY_IMPORT_26_OK");
        var factory = new Factory<>(SavedData26Acceptance::new, SavedData26Acceptance::read, null);
        var keys = List.of("mcfriend_места", "mcfriend_skills", "mcfriend_skills_" + UUID.randomUUID());
        for (int pass = 0; pass < 2; pass++) {
            try (var storage = new SavedDataStorage(dir, DataFixers.getDataFixer(), RegistryAccess.EMPTY)) {
                int expected = 14;
                for (String key : keys) {
                    var type = factory.type(key, RegistryAccess.EMPTY);
                    var data = storage.computeIfAbsent(type);
                    if (pass == 0) {
                        data.value = expected;
                        data.setDirty();
                    } else if (data.value != expected) {
                        throw new AssertionError(key + " returned " + data.value);
                    }
                    expected++;
                }
                storage.saveAndJoin();
            }
        }
        System.out.println("CI_SAVED_DATA_26_OK");
    }
}
