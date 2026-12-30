package net.donila.friend.entity;

import java.util.UUID;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** World calls for social actions. Read positions only inside loaded chunks. */
final class SocialWorld {
    final BoryaEntity who;
    final ServerLevel level;
    final Player player;

    SocialWorld(BoryaEntity who, Object player) {
        this.who = who;
        this.level = (ServerLevel)who.level();
        this.player = (Player)player;
    }

    static SocialWorld visit(BoryaEntity who, UUID id) {
        return new SocialWorld(who, id == null ? null : who.level().getPlayerByUUID(id));
    }

    static SocialWorld visitor(BoryaEntity who, UUID owner) {
        Player nearby = who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), 6,
            e -> e instanceof Player && e.isAlive() && !e.isSpectator() && !e.getUUID().equals(owner) && who.hasLineOfSight(e));
        return new SocialWorld(who, nearby);
    }

    boolean raining() { return level.isRaining(); }

    static String dimension(BoryaEntity who) { return who.level().dimension().location().toString(); }
    static long position(BoryaEntity who) { return who.blockPosition().asLong(); }
    static long day(BoryaEntity who) { return who.level().getDayTime() / SocialLife.DAY; }
    static String name(BoryaEntity who, UUID id) {
        Player p = who.level().getPlayerByUUID(id);
        return p == null ? "" : p.getName().getString();
    }

    boolean close(double range) {
        return player != null && player.isAlive() && !player.isSpectator() && player.level() == level
            && player.distanceToSqr(who) <= range * range && player.hasLineOfSight(who);
    }

    UUID id() { return player.getUUID(); }
    void tell(String text) {
        player.displayClientMessage(Component.literal(who.getName().getString() + " › " + text), false);
    }

    String held() { return itemId(player.getMainHandItem()); }
    String itemId(ItemStack item) { return BuiltInRegistries.ITEM.getKey(item.getItem()).toString(); }
    boolean edible() { return Food.edible(player.getMainHandItem()); }
    boolean handEmpty() { return player.getMainHandItem().isEmpty(); }
    boolean offer() {
        ItemStack one = player.getMainHandItem().copy();
        one.setCount(1);
        return who.stow(one).isEmpty();
    }
    void consume() { if (!player.getAbilities().instabuild) player.getMainHandItem().shrink(1); }
    double restores() { return Food.restores(player.getMainHandItem()); }

    long bed() { return who.bed().where() == null ? PersonalRoom.NONE : who.bed().where().asLong(); }
    boolean bedroom(long pos) {
        return BoryaBed.headboard(level, BlockPos.of(pos)) && BoryaBed.inHome(who.home().primaryHome(), BlockPos.of(pos));
    }

    long target() {
        HitResult hit = player.pick(6, 1, false);
        return hit.getType() == HitResult.Type.BLOCK ? ((BlockHitResult)hit).getBlockPos().asLong() : PersonalRoom.NONE;
    }
    boolean loaded(long pos) { return level.isLoaded(BlockPos.of(pos)); }
    long offset(long pos, int x, int y, int z) { return BlockPos.of(pos).offset(x, y, z).asLong(); }
    double distance(long pos) { return who.blockPosition().distSqr(BlockPos.of(pos)); }
    int light(long pos) { return level.getMaxLocalRawBrightness(BlockPos.of(pos)); }
    String block(long pos) { return BuiltInRegistries.BLOCK.getKey(level.getBlockState(BlockPos.of(pos)).getBlock()).getPath(); }
    boolean door(long pos) { return level.getBlockState(BlockPos.of(pos)).getBlock() instanceof DoorBlock; }
    boolean bedBlock(long pos) { return level.getBlockState(BlockPos.of(pos)).getBlock() instanceof BedBlock; }
    boolean air(long pos) { return level.isEmptyBlock(BlockPos.of(pos)); }
    boolean solid(long pos) {
        BlockPos at = BlockPos.of(pos);
        return !level.getBlockState(at).getCollisionShape(level, at).isEmpty();
    }
    boolean allowed(long pos) {
        return loaded(pos) && player != null && level.mayInteract(player, BlockPos.of(pos))
            && BoryaBed.inHome(who.home().primaryHome(), BlockPos.of(pos));
    }
    // A SocialWorld is scoped to one synchronous action, including its slot scan.
    private Container box;
    private long checked;
    Container chest(long packed) {
        if (box != null && checked == packed) return box;
        checked = packed;
        box = null;
        BlockPos pos = BlockPos.of(packed);
        if (!allowed(packed) || !HomeStorage.roomAccess(level, pos, who.home().primaryHome())) return null;
        Block block = level.getBlockState(pos).getBlock();
        if (!(block instanceof ChestBlock || block instanceof BarrelBlock)) return null;
        return box = level.getBlockEntity(pos) instanceof Container chest ? chest : null;
    }
    long other(long pos) { return HomeStorage.other(level, BlockPos.of(pos)).asLong(); }
    int size(Container chest) { return chest.getContainerSize(); }
    ItemStack slot(Container chest, int index) { return chest.getItem(index); }
    boolean griefing() { return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING); }
    boolean place(Container chest, int index, long packed) {
        ItemStack stack = slot(chest, index);
        if (!(stack.getItem() instanceof BlockItem item)) return false;
        BlockPos pos = BlockPos.of(packed);
        BlockState state = item.getBlock().defaultBlockState();
        if (!state.canSurvive(level, pos) || !level.isUnobstructed(state, pos, net.minecraft.world.phys.shapes.CollisionContext.empty())) return false;
        ItemStack reserved = chest.removeItem(index, 1);
        if (reserved.isEmpty()) return false;
        boolean placed = level.setBlockAndUpdate(pos, state);
        if (!placed) {
            if (stack.isEmpty()) chest.setItem(index, reserved);
            else stack.grow(1);
        }
        chest.setChanged();
        return placed;
    }
    boolean storeOne(Container chest, int slot) {
        ItemStack one = player.getMainHandItem().copy();
        one.setCount(1);
        if (chest == null || !chest.getItem(slot).isEmpty() || !chest.canPlaceItem(slot, one)) return false;
        chest.setItem(slot, one);
        chest.setChanged();
        return true;
    }
}
