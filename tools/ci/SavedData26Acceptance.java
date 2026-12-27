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
