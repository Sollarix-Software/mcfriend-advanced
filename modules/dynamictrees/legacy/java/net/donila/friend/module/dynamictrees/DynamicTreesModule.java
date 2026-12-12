package net.donila.friend.module.dynamictrees;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModule;
import net.donila.friend.module.FriendModules;
import net.donila.friend.talk.Remark;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.Box;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

public final class DynamicTreesModule implements FriendModule {
    private static final String ID = "dynamictrees";
    private static final Map<BoryaEntity, Long> CLEARING = new WeakHashMap<>();

    @Override public String id() { return ID; }

    public static boolean branch(BlockState state) {
        if (!FriendModules.enabled(ID) || !FriendModules.option(ID + ".felling", true)) return false;
        for (Class<?> type = state.getBlock().getClass(); type != null; type = type.getSuperclass()) {
            if (type.getName().contains(".dynamictrees.") && type.getSimpleName().equals("BranchBlock")) return true;
        }
        return false;
    }

    public static boolean seed(Item item) {
        if (!FriendModules.enabled(ID) || !FriendModules.option(ID + ".planting", true)) return false;
        for (Class<?> type = item.getClass(); type != null; type = type.getSuperclass()) {
            if (type.getName().contains(".dynamictrees.") && type.getSimpleName().equals("Seed")) return true;
        }
        return false;
    }

    public static BlockState sapling(Item item) {
        try {
            Object species = item.getClass().getMethod("getSpecies").invoke(item);
            Object result = species.getClass().getMethod("getSapling").invoke(species);
            if (result instanceof Optional<?>) {
                Object block = ((Optional<?>)result).orElse(null);
                if (block instanceof Block) return ((Block)block).getDefaultState();
            }
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.debug("Could not resolve a dynamic sapling", e);
        }
        return Blocks.AIR.getDefaultState();
    }

    public static boolean plant(BoryaEntity who, ServerWorld level, BlockPos pos, ItemStack seed) {
        try {
            Method plant = seed.getItem().getClass().getMethod("doPlanting", World.class,
                BlockPos.class, PlayerEntity.class, ItemStack.class);
            if (!Boolean.TRUE.equals(plant.invoke(seed.getItem(), level, pos, null, seed))) return false;
            Remark.say2(who, McFriend.id("dynamic_tree_planted"), null);
            who.diary().write(level.getTime(), "посадил динамическое дерево",
                "", seed.getName().getString(), 1, "Dynamic Trees");
            return true;
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.debug("Could not plant a dynamic sapling", e);
            return false;
        }
    }

    private static boolean root(BlockState state) {
        for (Class<?> type = state.getBlock().getClass(); type != null; type = type.getSuperclass()) {
            if (type.getSimpleName().equals("RootyBlock") && type.getName().contains(".dynamictrees.")) return true;
        }
        return false;
    }

    public static boolean waiting(BoryaEntity borya) {
        Long until = CLEARING.get(borya);
        return until != null && until > borya.getEntityWorld().getTime();
    }

    public static boolean fell(BoryaEntity borya, ServerWorld level, BlockPos cut, BlockState branch) {
        if (!root(level.getBlockState(cut.down())) || borya.getMainHandStack().isEmpty()
                || !level.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) return false;
        Vec3d aim = new Vec3d(cut.getX() + 0.5, cut.getY() + 0.7, cut.getZ() + 0.5);
        BlockHitResult hit = level.raycast(new RaycastContext(new Vec3d(borya.getX(), borya.getEyeY(), borya.getZ()), aim,
            RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, borya));
        if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(cut)
                || hit.getSide().getAxis() == Direction.Axis.Y) return false;
        Direction side = hit.getSide();
        BlockPos escape = escape(level, borya.getBlockPos(), side);
        if (escape == null) {
            Remark.say2(borya, McFriend.id("dynamic_tree_blocked"), null);
            return false;
        }
        // A tree can be tall, and the mod can vary its crown. Yield to nearby players and mobs.
        Box fallArea = new Box(cut).stretch(side.getOpposite().getOffsetX() * 32, 12,
            side.getOpposite().getOffsetZ() * 32).expand(5);
        if (!level.getEntitiesByClass(LivingEntity.class, fallArea, entity -> entity != borya).isEmpty()) return false;

        try {
            Method fell = branch.getBlock().getClass().getMethod("futureBreak",
                BlockState.class, World.class, BlockPos.class, LivingEntity.class);
            borya.setSneaking(false);
            borya.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, aim);
            fell.invoke(branch.getBlock(), branch, level, cut, borya);
            if (level.getBlockState(cut) == branch) return false;
            Remark.say2(borya, McFriend.id("dynamic_tree_falls"), null);
            if (borya.addScoreboardTag("mcfriend.dynamic_tree_learned")) {
                borya.diary().write(level.getTime(), "научился валить динамические деревья",
                    "", branch.getBlock().getName().getString(), 1, "Dynamic Trees");
            }
            CLEARING.put(borya, level.getTime() + 120);
            borya.sendTo(escape);
            return true;
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.debug("Could not fell the dynamic tree at {}", cut, e);
            return false;
        }
    }

    private static BlockPos escape(ServerWorld level, BlockPos start, Direction away) {
        for (Direction side : new Direction[]{away.rotateYClockwise(), away.rotateYCounterclockwise()}) {
            boolean clear = true;
            BlockPos step = start;
            for (int i = 0; i < 4; i++) {
                step = step.offset(side);
                BlockPos floor = step.down();
                if (!level.isChunkLoaded(step) || !level.getWorldBorder().contains(step)
                        || !level.isAir(step) || !level.isAir(step.up())
                        || !level.getBlockState(floor).isSideSolidFullSquare(level, floor, Direction.UP)) {
                    clear = false;
                    break;
                }
            }
            if (clear) return step;
        }
        return null;
    }
}
