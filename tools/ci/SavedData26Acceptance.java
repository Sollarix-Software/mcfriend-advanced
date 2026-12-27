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
        net.donila.friend.platform.FabricPortEntityData.initialize();
        var serializer = net.donila.friend.platform.FabricPortEntityData.COMPOUND;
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
