import java.lang.reflect.Modifier;
import net.donila.friend.platform.EntityCompat;
import net.donila.friend.platform.FurnaceData;
import net.donila.friend.platform.GameCompat;
import net.donila.friend.platform.ResourceIds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** The shared call sites must see the right vanilla descriptors, including inherited methods. */
public final class AdapterAcceptance {
    public static void main(String[] args) throws Exception {
        NbtAcceptance.main(args);
        net.donila.friend.platform.FurnaceAcceptance.verify();
        var own = ResourceIds.of("mcfriend", "gui/skills");
        if (!own.equals(ResourceIds.parse("mcfriend:gui/skills"))
                || !ResourceIds.vanilla("stone").equals(ResourceIds.parse("minecraft:stone"))) {
            throw new AssertionError("Resource namespace changed");
        }
        check(EntityCompat.class.getMethod("createForReplay", ServerLevel.class, String.class), Entity.class);
        check(FurnaceData.class.getMethod("burnTime", ServerLevel.class, AbstractFurnaceBlockEntity.class), int.class);
        check(GameCompat.class.getMethod("random", Entity.class), net.minecraft.util.RandomSource.class);
        boolean values = args[0].equals("values");
        Class<?> input = values ? Class.forName("net.minecraft.world.level.storage.ValueInput") : CompoundTag.class;
        Class<?> output = values ? Class.forName("net.minecraft.world.level.storage.ValueOutput") : CompoundTag.class;
        check(EntityCompat.class.getMethod("readBag", Entity.class, SimpleContainer.class, input), void.class);
        check(EntityCompat.class.getMethod("writeBag", Entity.class, SimpleContainer.class, output), void.class);
        System.out.println("CI_NATIVE_ADAPTERS_OK " + args[1]);
    }

    private static void check(java.lang.reflect.Method method, Class<?> result) {
        if (!Modifier.isStatic(method.getModifiers()) || method.getReturnType() != result) {
            throw new AssertionError(method);
        }
    }
}
