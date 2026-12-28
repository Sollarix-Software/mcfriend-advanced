import java.util.List;
import java.util.Map;
import net.donila.friend.skills.SkillNbt;
import net.donila.friend.platform.NbtCompat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** Exercise the selected adapter with the real Minecraft tag classes. */
public final class NbtAcceptance {
    public static void main(String[] args) {
        CompoundTag root = new CompoundTag();
        ListTag entries = new ListTag();
        entries.add(new CompoundTag());
        root.put("entries", entries);
        root.putInt("value", 7);
        if (!NbtCompat.contains(root, "value", Tag.TAG_INT)
                || NbtCompat.contains(root, "value", Tag.TAG_STRING)
                || NbtCompat.contains(root, "absent", Tag.TAG_INT)
                || !NbtCompat.list(root, "absent", Tag.TAG_COMPOUND).isEmpty()
                || !NbtCompat.list(root, "value", Tag.TAG_INT).isEmpty()
                || !NbtCompat.list(root, "entries", Tag.TAG_STRING).isEmpty()
                || NbtCompat.list(root, "entries", Tag.TAG_COMPOUND).size() != 1) {
            throw new AssertionError("Wrong typed NBT read");
        }
        SkillNbt skills = new SkillNbt(root);
        skills.putStrings("открытые", List.of("borya.и1", "fight.м1"));
        skills.putIntegers("стенкиПоказаны", List.of(1, 2));
        skills.putLongs("friendshipCooldowns", Map.of("walk", 9_000_000_000L));
        skills.putBoolean("первыйУголь", true);
        skills.putLong("прожито", 123456789012L);
        if (!skills.strings("открытые").equals(List.of("borya.и1", "fight.м1"))
                || !skills.integers("стенкиПоказаны").equals(List.of(1, 2))
                || !skills.longs("friendshipCooldowns").equals(Map.of("walk", 9_000_000_000L))
                || !skills.integers("открытые").isEmpty() || !skills.strings("стенкиПоказаны").isEmpty()
                || !skills.getBoolean("первыйУголь") || skills.getLong("прожито") != 123456789012L
                || skills.getInt("value") != 7 || skills.contains("absent")) {
            throw new AssertionError("Wrong skill tag conversion");
        }
        System.out.println("CI_TYPED_NBT_OK");
    }
}
