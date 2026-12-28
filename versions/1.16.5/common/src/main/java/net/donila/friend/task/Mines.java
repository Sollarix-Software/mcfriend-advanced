/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.donila.friend.shim.ServerValues;
import net.donila.friend.shim.Boxes;

import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.donila.friend.move.Breaking;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Pickaxe;
import net.donila.friend.task.Underground;
import net.donila.friend.task.HimselfIntoMine;
import net.donila.friend.task.LearnsToDig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.RedstoneOreBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.registry.Registry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;

public final class Mines extends VeinWork<ServerWorld, BlockPos, Vec3d, BlockState, Item, ItemStack> {
    static final Item COAL = Items.COAL;
    static final Item RAW_IRON = Items.IRON_ORE;
    static final Item LAPIS_LAZULI = Items.LAPIS_LAZULI;
    static final Item RAW_GOLD = Items.GOLD_ORE;
    static final Item REDSTONE = Items.REDSTONE;
    static final Item DIAMOND = Items.DIAMOND;
    static final Item EMERALD = Items.EMERALD;
    static final List<FirstTime> FIRST = discoveries();

    static boolean show3(ItemStack s) { return discovery(s.getItem()); }

    private static BlockState light(ServerWorld world3, BlockPos b, BlockState s) {
        if (s.getBlock() instanceof RedstoneOreBlock && !((Boolean)s.get((Property)RedstoneOreBlock.LIT)).booleanValue()) {
            s = (BlockState)s.with((Property)RedstoneOreBlock.LIT, (Comparable)Boolean.valueOf(true));
            world3.setBlockState(b, s, 3);
        }
        return s;
    }

    @Override double surface(ServerWorld world, BlockPos p) {
        VoxelShape form = world.getBlockState(p).getCollisionShape(world, p);
        return form.isEmpty() ? Double.NaN : p.getY() + form.getMax(Direction.Axis.Y);
    }
    @Override Vec3d eyeAbove(BoryaEntity who, double top) {
        return new Vec3d(who.getX(), top + who.getStandingEyeHeight(), who.getZ());
    }

    @Override ServerWorld server(BoryaEntity who) { return MinePort.server(who); }
    @Override BlockPos standing(ServerWorld world, BoryaEntity who) { return Pickaxe.whereStands(world, who); }
    @Override BlockPos feet(BoryaEntity who) { return ErrandWorld.block(who); }
    @Override BlockPos freeze(BlockPos pos) { return pos.toImmutable(); }
    @Override BlockPos below(BlockPos pos) { return pos.down(); }
    @Override long key(BlockPos pos) { return pos.asLong(); }
    @Override boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    @Override Vec3d eye(BoryaEntity who) { return new Vec3d(who.getX(), who.getEyeY(), who.getZ()); }
    @Override double reach(BlockPos pos, Vec3d eye) { return Boxes.squaredDistanceTo(new Box(pos), eye); }
    @Override double distance(BoryaEntity who, BlockPos b) { return Math.sqrt(who.squaredDistanceTo(Vec3d.ofCenter(b))); }
    @Override boolean reaches(ServerWorld world, BoryaEntity who, Vec3d eye, BlockPos pos, double range) {
        return Pickaxe.willReachFor(world, who, eye, pos, range);
    }
    @Override boolean mayUnderSelf(ServerWorld world, BlockPos pos) { return Pickaxe.mayUnderSelf(world, pos); }
    @Override boolean nearer(BoryaEntity who, BlockPos place, BlockPos target) { return Pickaxe.nearest(who, place, target); }
    @Override BlockPos nearPlace(ServerWorld world, BoryaEntity who, BlockPos target) { return Pickaxe.whereGettingUp(world, who, target); }
    @Override BlockPos buildingPlace(ServerWorld world, BoryaEntity who, BlockPos target) { return Pickaxe.whereBuilding(world, who, target); }
    @Override BlockPos withoutRay(ServerWorld world, BoryaEntity who, BlockPos target) { return Pickaxe.whereGettingUpWithoutRay(world, who, target); }
    @Override BlockPos screen(ServerWorld world, BoryaEntity who, BlockPos target) { return Pickaxe.screen(world, who, target); }
    @Override BlockPos blocking(ServerWorld world, BoryaEntity who, BlockPos target) { return Pickaxe.interference(world, who, target); }
    @Override boolean lava(ServerWorld world, BoryaEntity who, BlockPos target) { return Pickaxe.placeLava2(world, who, target); }
    @Override boolean clear(BoryaEntity who, ServerWorld world, BlockPos pos) { return Burrow.diggingOut(who, world, pos, this); }
    @Override boolean send(BoryaEntity who, BlockPos target, boolean exact) {
        return exact ? who.sendToExact(target) : ErrandWorld.send(who, target);
    }
    @Override void unreachable(Pickaxe toward, ServerWorld world, BlockPos target) { toward.cannotReach2(world, target); }
    @Override void bad(Pickaxe toward, BlockPos target) { toward.badPlace2(target); }
    @Override void byLava(Pickaxe toward, ServerWorld world, BlockPos target) { toward.byLava(world, target); }
    @Override void defer(Pickaxe toward, BlockPos target) { toward.deferred3(target); }
    @Override boolean supportsPlayer(ServerWorld world, BlockPos pos) { return Pickaxe.supportsPlayer(world, pos); }
    @Override BlockState oreState(ServerWorld world, BlockPos pos) { return light(world, pos, world.getBlockState(pos)); }

    @Override boolean protectPick(BoryaEntity who, BlockState state) { return Pickaxe.masterNNotTake(who, state); }
    @Override void equip(BoryaEntity who, BlockState state) { who.toolFor(state); }
    @Override ItemStack held(BoryaEntity who) { return who.getMainHandStack(); }
    @Override boolean suitable(ItemStack stack, BlockState s) { return stack.isSuitableFor(s); }
    @Override double strike(BoryaEntity who, ServerWorld world3, BlockPos b, BlockState s, boolean swing) {
        Vec3d middle = Vec3d.ofCenter((Vec3i)b);
        Gaze.eye3(who, middle);
        who.digDoes();
        if (swing) {
            who.swingHand(Hand.MAIN_HAND);
            BlockSoundGroup sound = s.getSoundGroup();
            world3.playSound(null, b, ServerValues.hit(sound), SoundCategory.BLOCKS, (sound.getVolume() + 1.0f) / 8.0f, sound.getPitch() * 0.5f);
            world3.spawnParticles((ParticleEffect)new BlockStateParticleEffect(ParticleTypes.BLOCK, s), middle.x, middle.y, middle.z, 6, 0.3, 0.3, 0.3, 0.02);
            if (s.getBlock() instanceof RedstoneOreBlock) {
                world3.spawnParticles((ParticleEffect)DustParticleEffect.DEFAULT, middle.x, middle.y, middle.z, 8, 0.45, 0.45, 0.45, 0.0);
            }
        }
        return Breaking.ticksHowOnPrepGround(world3, b, s, who);
    }
    @Override void cracks(ServerWorld world, BoryaEntity who, BlockPos pos, int stage) {
        world.setBlockBreakingInfo(who.getEntityId(), pos, stage);
    }
    @Override boolean formerOwner(ItemStack stack) { return FormerOwnerPickaxe.she(stack); }
    @Override Map<Item, Integer> inventory(BoryaEntity who) { return Pickaxe.oreByHim(who); }
    @Override boolean harvest(ServerWorld world, BoryaEntity who, BlockPos pos, BlockState state) {
        return Pickaxe.harvest(world, who, pos, state, true);
    }
    @Override double random(BoryaEntity who) { return who.getEntityWorld().random.nextDouble(); }
    @Override void bonus(ServerWorld world3, BoryaEntity who, BlockPos b, BlockState s) {
        Vec3d middle = Vec3d.ofCenter(b);
        for (ItemStack thing2 : Block.getDroppedStacks((BlockState)s, (ServerWorld)world3, (BlockPos)b, null, (Entity)who, (ItemStack)ItemStack.EMPTY)) {
            Block.dropStack((World)world3, (BlockPos)b, (ItemStack)thing2);
        }
        world3.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, middle.x, middle.y, middle.z, 14, 0.45, 0.45, 0.45, 0.0);
    }
    @Override void collect(BoryaEntity who, BlockPos pos) { who.underBack(pos); }
    @Override boolean floor(BoryaEntity who, BlockPos pos) { return who.ownMine().floor2(pos); }
    @Override void repair(Pickaxe tool, BlockPos pos) { tool.floorKnockedOut.add(pos); }
    @Override boolean wears(ItemStack stack) { return stack.isDamageable(); }
    @Override void wear(BoryaEntity who, ItemStack stack) { stack.damage(1, who.getEntityWorld().random, null); }
    @Override void gained(Pickaxe toward, Item item, int amount) { toward.mines(item, amount); }
    @Override boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override int remaining(ItemStack stack) { return stack.getMaxDamage() - stack.getDamage(); }
    @Override int remainingOwner(ItemStack stack) { return FormerOwnerPickaxe.remained(stack); }
    @Override String itemName(ItemStack stack) { return Registry.ITEM.getId(stack.getItem()).getPath(); }
    @Override void inTrip(BoryaEntity who, BlockPos pos, Underground.Ore ore) { HimselfIntoMine.inTallyTrip(who, pos, ore); }
    @Override void displayFirst(BoryaEntity who, FirstTime p) {
        show2(who, new ItemStack(p.piece3()), () -> Remark.say2(who, p.kind(), this));
    }

    @Override void showCrack(BoryaEntity who, ItemStack tool) { show2(who, tool, () -> Remark.say2(who, Lines.MINE_PICKAXE_CRACKLE, this)); }

    @Override boolean hasContainer(BoryaEntity who) { return who.bag() instanceof SimpleInventory; }
    @Override ItemStack addCopy(BoryaEntity who, ItemStack stack) { return ((SimpleInventory)who.bag()).addStack(stack.copy()); }
    @Override int amount(ItemStack stack) { return stack.getCount(); }
    @Override ItemStack none() { return ItemStack.EMPTY; }
    @Override void setMain(BoryaEntity who, ItemStack stack) { who.setStackInHand(Hand.MAIN_HAND, stack); }
    @Override boolean leftEmpty(BoryaEntity who) { return who.getOffHandStack().isEmpty(); }
    @Override void storeLeft(BoryaEntity who) {
        who.equipStack(EquipmentSlot.OFFHAND, who.stow(who.getOffHandStack()));
    }
    @Override void display(BoryaEntity who, ItemStack stack) {
        LearnsToDig.PICK.display(who, stack);
        who.pickaxe().show2 = stack.getItem();
    }
    @Override Vec3d displayPosition(BoryaEntity who) { return LearnsToDig.whereHand(who); }
    @Override void lookAt(BoryaEntity who, Vec3d position) { who.eyes().look2(position, false); }

    @Override BlockPos found(ServerWorld world, BoryaEntity who, Pickaxe toward) { return toward.found(world, who); }
    @Override boolean begin(ServerWorld world, BoryaEntity who, Pickaxe toward, BlockPos first) { return toward.began2(world, who, first); }
    @Override boolean loaded(ServerWorld world, BlockPos pos) { return world.isChunkLoaded(pos); }
    @Override boolean matches(ServerWorld world, BlockPos pos, Underground.Ore ore) { return Pickaxe.oreWhether(world, pos, ore); }

    @Override BlockPos nextBlock(BoryaEntity who, BlockPos last) { return who.pickaxe().next(MinePort.server(who), who, last); }
    @Override void clearCracks(BoryaEntity who, BlockPos position) { MinePort.server(who).setBlockBreakingInfo(who.getEntityId(), position, -1); }
    @Override void releaseGaze(BoryaEntity who, Vec3d hand) { Gaze.release2(who, hand); }

    record FirstTime(Item piece3, BooleanSupplier was, Runnable willSay, Identifier kind) {
    }

}

