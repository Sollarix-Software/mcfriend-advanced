package net.donila.friend.skills;
import net.donila.friend.shim.ServerValues;
import net.donila.friend.box.HomeStorage;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.registry.Registry;

public final class FriendshipChests {
    private FriendshipChests() {}

    public static int rank(ServerWorld world, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty() || stack.hasTag() || stack.getMaxCount() <= 1) return -1;
        String category = FriendshipRules.categoryOfItem(Registry.ITEM.getId(stack.getItem()).toString());
        String name = stack.getName().getString();
        BlockPos second = HomeStorage.other(world, pos);
        ChestLabels<ItemStack> labels = new ChestLabels<>(category, name, sample -> HomeStorage.same(stack, sample));
        if (!scan(world, pos, labels)) return -1;
        if (!second.equals(pos) && !scan(world, second, labels)) return -1;
        return labels.result();
    }

    private static boolean scan(ServerWorld world, BlockPos half, ChestLabels<ItemStack> labels) {
        if (!labels.signs(Direction.values(), side -> {
            BlockPos neighbor = half.offset(side);
            if (!world.getChunkManager().isChunkLoaded(neighbor.getX() >> 4, neighbor.getZ() >> 4)) return null;
            if (!(world.getBlockEntity(neighbor) instanceof SignBlockEntity)) return "";
            SignBlockEntity sign = (SignBlockEntity)world.getBlockEntity(neighbor);
            StringBuilder label = new StringBuilder();
            for (int line = 0; line < 4; line++) label.append(ServerValues.line(sign, line).getString()).append(' ');
            return label.toString().trim();
        })) return false;
        labels.frames(world.getEntitiesByClass(ItemFrameEntity.class, new net.minecraft.util.math.Box(half).expand(1.1),
            entity -> true), ItemFrameEntity::getHeldItemStack, ItemStack::isEmpty,
            sample -> Registry.ITEM.getId(sample.getItem()).toString());
        return true;
    }
}
