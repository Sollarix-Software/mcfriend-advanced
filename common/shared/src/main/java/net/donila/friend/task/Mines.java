package net.donila.friend.task;

import net.donila.friend.platform.GameCompat;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.donila.friend.move.Breaking;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Mines extends VeinWork<ServerLevel, BlockPos, Vec3, BlockState, Item, ItemStack> {
    static final Item COAL = Items.COAL;
    static final Item RAW_IRON = Items.RAW_IRON;
    static final Item LAPIS_LAZULI = Items.LAPIS_LAZULI;
    static final Item RAW_GOLD = Items.RAW_GOLD;
    static final Item REDSTONE = Items.REDSTONE;
    static final Item DIAMOND = Items.DIAMOND;
    static final Item EMERALD = Items.EMERALD;
    static final List<FirstTime> FIRST = discoveries();

    static boolean show3(ItemStack s) { return discovery(s.getItem()); }

    private static BlockState light(ServerLevel world3, BlockPos b, BlockState s) {
        if (s.getBlock() instanceof RedStoneOreBlock && !(Boolean)s.getValue(RedStoneOreBlock.LIT)) {
            s = (BlockState)s.setValue(RedStoneOreBlock.LIT, true);
            world3.setBlock(b, s, 3);
        }

        return s;
    }

    @Override double surface(ServerLevel world, BlockPos p) {
        VoxelShape form = world.getBlockState(p).getCollisionShape(world, p);
        return form.isEmpty() ? Double.NaN : p.getY() + form.max(Axis.Y);
    }
    @Override Vec3 eyeAbove(BoryaEntity who, double top) {
        return new Vec3(who.getX(), top + who.getEyeHeight(), who.getZ());
    }

    @Override ServerLevel server(BoryaEntity who) { return MinePort.server(who); }
    @Override BlockPos standing(ServerLevel world, BoryaEntity who) { return Pickaxe.whereStands(world, who); }
    @Override BlockPos feet(BoryaEntity who) { return ErrandWorld.block(who); }
    @Override BlockPos freeze(BlockPos pos) { return pos.immutable(); }
    @Override BlockPos below(BlockPos pos) { return pos.below(); }
    @Override long key(BlockPos pos) { return pos.asLong(); }
    @Override boolean grounded(BoryaEntity who) { return who.onGround(); }
    @Override Vec3 eye(BoryaEntity who) { return who.getEyePosition(); }
    @Override double reach(BlockPos pos, Vec3 eye) { return new AABB(pos).distanceToSqr(eye); }
    @Override double distance(BoryaEntity who, BlockPos b) { return Math.sqrt(who.distanceToSqr(Vec3.atCenterOf(b))); }
    @Override boolean reaches(ServerLevel world, BoryaEntity who, Vec3 eye, BlockPos pos, double range) {
        return Pickaxe.willReachFor(world, who, eye, pos, range);
    }
    @Override boolean mayUnderSelf(ServerLevel world, BlockPos pos) { return Pickaxe.mayUnderSelf(world, pos); }
    @Override boolean nearer(BoryaEntity who, BlockPos place, BlockPos target) { return Pickaxe.nearest(who, place, target); }
    @Override BlockPos nearPlace(ServerLevel world, BoryaEntity who, BlockPos target) { return Pickaxe.whereGettingUp(world, who, target); }
    @Override BlockPos buildingPlace(ServerLevel world, BoryaEntity who, BlockPos target) { return Pickaxe.whereBuilding(world, who, target); }
    @Override BlockPos withoutRay(ServerLevel world, BoryaEntity who, BlockPos target) { return Pickaxe.whereGettingUpWithoutRay(world, who, target); }
    @Override BlockPos screen(ServerLevel world, BoryaEntity who, BlockPos target) { return Pickaxe.screen(world, who, target); }
    @Override BlockPos blocking(ServerLevel world, BoryaEntity who, BlockPos target) { return Pickaxe.interference(world, who, target); }
    @Override boolean lava(ServerLevel world, BoryaEntity who, BlockPos target) { return Pickaxe.placeLava2(world, who, target); }
    @Override boolean clear(BoryaEntity who, ServerLevel world, BlockPos pos) { return Burrow.diggingOut(who, world, pos, this); }
    @Override boolean send(BoryaEntity who, BlockPos target, boolean exact) {
        return exact ? who.sendToExact(target) : ErrandWorld.send(who, target);
    }
    @Override void unreachable(Pickaxe toward, ServerLevel world, BlockPos target) { toward.cannotReach2(world, target); }
    @Override void bad(Pickaxe toward, BlockPos target) { toward.badPlace2(target); }
    @Override void byLava(Pickaxe toward, ServerLevel world, BlockPos target) { toward.byLava(world, target); }
    @Override void defer(Pickaxe toward, BlockPos target) { toward.deferred3(target); }
    @Override boolean supportsPlayer(ServerLevel world, BlockPos pos) { return Pickaxe.supportsPlayer(world, pos); }
    @Override BlockState oreState(ServerLevel world, BlockPos pos) { return light(world, pos, world.getBlockState(pos)); }

    @Override boolean protectPick(BoryaEntity who, BlockState state) { return Pickaxe.masterNNotTake(who, state); }
    @Override void equip(BoryaEntity who, BlockState state) { who.toolFor(state); }
    @Override ItemStack held(BoryaEntity who) { return who.getMainHandItem(); }
    @Override boolean suitable(ItemStack stack, BlockState s) { return stack.isCorrectToolForDrops(s); }
    @Override double strike(BoryaEntity who, ServerLevel world3, BlockPos b, BlockState s, boolean swing) {
        Vec3 middle = Vec3.atCenterOf(b);
        Gaze.eye3(who, middle);
        who.digDoes();
        if (swing) {
            who.swing(InteractionHand.MAIN_HAND);
            SoundType sound = s.getSoundType();
            world3.playSound(null, b, sound.getHitSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
            world3.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), middle.x, middle.y, middle.z, 6, 0.3, 0.3, 0.3, 0.02);
            if (s.getBlock() instanceof RedStoneOreBlock) {
                world3.sendParticles(DustParticleOptions.REDSTONE, middle.x, middle.y, middle.z, 8, 0.45, 0.45, 0.45, 0.0);
            }
        }
        return Breaking.ticksHowOnPrepGround(world3, b, s, who);
    }
    @Override void cracks(ServerLevel world, BoryaEntity who, BlockPos pos, int stage) {
        world.destroyBlockProgress(who.getId(), pos, stage);
    }
    @Override boolean formerOwner(ItemStack stack) { return FormerOwnerPickaxe.she(stack); }
    @Override Map<Item, Integer> inventory(BoryaEntity who) { return Pickaxe.oreByHim(who); }
    @Override boolean harvest(ServerLevel world, BoryaEntity who, BlockPos pos, BlockState state) {
        return Pickaxe.harvest(world, who, pos, state, true);
    }
    @Override double random(BoryaEntity who) { return who.getRandom().nextDouble(); }
    @Override void bonus(ServerLevel world3, BoryaEntity who, BlockPos b, BlockState s) {
        Vec3 middle = Vec3.atCenterOf(b);
        for (ItemStack thing2 : Block.getDrops(s, world3, b, null, who, ItemStack.EMPTY)) {
            Block.popResource(world3, b, thing2);
        }

        world3.sendParticles(ParticleTypes.HAPPY_VILLAGER, middle.x, middle.y, middle.z, 14, 0.45, 0.45, 0.45, 0.0);
    }
    @Override void collect(BoryaEntity who, BlockPos pos) { who.underBack(pos); }
    @Override boolean floor(BoryaEntity who, BlockPos pos) { return who.ownMine().floor2(pos); }
    @Override void repair(Pickaxe tool, BlockPos pos) { tool.floorKnockedOut.add(pos); }
    @Override boolean wears(ItemStack stack) { return stack.isDamageableItem(); }
    @Override void wear(BoryaEntity who, ItemStack stack) { GameCompat.wearMainHand(stack, who); }
    @Override void gained(Pickaxe toward, Item item, int amount) { toward.mines(item, amount); }
    @Override boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override int remaining(ItemStack stack) { return stack.getMaxDamage() - stack.getDamageValue(); }
    @Override int remainingOwner(ItemStack stack) { return FormerOwnerPickaxe.remained(stack); }
    @Override String itemName(ItemStack stack) { return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(); }
    @Override void inTrip(BoryaEntity who, BlockPos pos, Underground.Ore ore) { HimselfIntoMine.inTallyTrip(who, pos, ore); }
    @Override void displayFirst(BoryaEntity who, FirstTime p) {
        show2(who, new ItemStack(p.piece3()), () -> Remark.say2(who, p.kind(), this));
    }

    @Override void showCrack(BoryaEntity who, ItemStack tool) { show2(who, tool, () -> Remark.say2(who, Lines.MINE_PICKAXE_CRACKLE, this)); }

    @Override boolean hasContainer(BoryaEntity who) { return who.bag() instanceof SimpleContainer; }
    @Override ItemStack addCopy(BoryaEntity who, ItemStack stack) { return ((SimpleContainer)who.bag()).addItem(stack.copy()); }
    @Override int amount(ItemStack stack) { return stack.getCount(); }
    @Override ItemStack none() { return ItemStack.EMPTY; }
    @Override void setMain(BoryaEntity who, ItemStack stack) { who.setItemInHand(InteractionHand.MAIN_HAND, stack); }
    @Override boolean leftEmpty(BoryaEntity who) { return who.getOffhandItem().isEmpty(); }
    @Override void storeLeft(BoryaEntity who) {
        who.setItemSlot(EquipmentSlot.OFFHAND, who.stow(who.getOffhandItem()));
    }
    @Override void display(BoryaEntity who, ItemStack stack) {
        LearnsToDig.PICK.display(who, stack);
        who.pickaxe().show2 = stack.getItem();
    }
    @Override Vec3 displayPosition(BoryaEntity who) { return LearnsToDig.whereHand(who); }
    @Override void lookAt(BoryaEntity who, Vec3 position) { who.eyes().look2(position, false); }

    @Override BlockPos found(ServerLevel world, BoryaEntity who, Pickaxe toward) { return toward.found(world, who); }
    @Override boolean begin(ServerLevel world, BoryaEntity who, Pickaxe toward, BlockPos first) { return toward.began2(world, who, first); }
    @Override boolean loaded(ServerLevel world, BlockPos pos) { return world.isLoaded(pos); }
    @Override boolean matches(ServerLevel world, BlockPos pos, Underground.Ore ore) { return Pickaxe.oreWhether(world, pos, ore); }

    @Override BlockPos nextBlock(BoryaEntity who, BlockPos last) { return who.pickaxe().next(MinePort.server(who), who, last); }
    @Override void clearCracks(BoryaEntity who, BlockPos position) { MinePort.server(who).destroyBlockProgress(who.getId(), position, -1); }
    @Override void releaseGaze(BoryaEntity who, Vec3 hand) { Gaze.release2(who, hand); }

    record FirstTime(Item piece3, BooleanSupplier was, Runnable willSay, ResourceLocation kind) {
    }

}
