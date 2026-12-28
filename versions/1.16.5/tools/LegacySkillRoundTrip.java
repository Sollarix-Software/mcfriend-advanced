package net.donila.friend.skills;

import java.util.Arrays;
import java.util.UUID;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.PersistentStateManager;

/** Run the converted Forge sources before remapping, against the named game on Java 8. */
public final class LegacySkillRoundTrip {
    public static void main(String[] args) throws Exception {
        personalFiles();
        WorldSkills original = new WorldSkills();
        original.opens2 = Arrays.asList("borya.build_fence", "borya.build_wall", "borya.и1");
        original.pointsBoryaTake = 3;
        original.wallMineShow = Arrays.asList(1, 2);
        original.friendshipCooldowns.put("night", 9000000000L);
        original.livedThrough = 24000L;

        WorldSkills copy = new WorldSkills();
        copy.fromTag(original.writeNbt(new NbtCompound()));
        if (copy.pointsBoryaTake != 2 || copy.buildingPointsEarned != 2 || copy.livedThrough != 24000L
                || !copy.opens2.contains("building.build_wall") || !copy.wallMineShow.equals(original.wallMineShow)
                || !copy.friendshipCooldowns.equals(original.friendshipCooldowns)) {
            throw new AssertionError("Lost legacy skill data");
        }
        NbtCompound saved = copy.writeNbt(new NbtCompound());
        copy.fromTag(saved);
        if (!saved.equals(copy.writeNbt(new NbtCompound()))) throw new AssertionError("Unstable second save");

        WorldSkills.get().pointsFear = 3;
        OpenSkills.opens2("borya", "бой");
        if (!SkillRules.buy("fight", "м1") || SkillRules.buy("fight", "м2")
                || !SkillRules.buy("fight", "б1") || !SkillRules.buy("fight", "м2")
                || FightProgress.points() != 0) throw new AssertionError("Invalid combat tier or balance");
        System.out.println("CI_LEGACY_JAVA8_SKILLS_OK");
    }

    private static void personalFiles() throws Exception {
        Path directory = Files.createTempDirectory("mcfriend-skills-");
        String base = "mcfriend_skills";
        String[] keys = {base, base + "_" + UUID.randomUUID(), base + "_" + UUID.randomUUID()};
        try {
            PersistentStateManager manager = new PersistentStateManager(directory.toFile(), null);
            java.lang.reflect.Constructor<WorldSkills> named = WorldSkills.class.getDeclaredConstructor(String.class);
            named.setAccessible(true);
            for (int i = 0; i < keys.length; i++) {
                WorldSkills skills = i == 0 ? new WorldSkills() : named.newInstance(keys[i]);
                skills.pointsFear = 10 + i;
                skills.changed();
                manager.set(skills);
            }
            manager.save();
            for (int i = 0; i < keys.length; i++) {
                NbtCompound file = NbtIo.readCompressed(directory.resolve(keys[i] + ".dat").toFile());
                WorldSkills restored = new WorldSkills();
                restored.fromTag(file.getCompound("data"));
                if (restored.pointsFear != 10 + i) throw new AssertionError("Wrong skills in " + keys[i]);
            }
        } finally {
            for (String key : keys) Files.deleteIfExists(directory.resolve(key + ".dat"));
            Files.deleteIfExists(directory);
        }
    }
}
