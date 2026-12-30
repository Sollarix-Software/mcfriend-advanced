package net.donila.friend.entity;

import java.util.UUID;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.text.LiteralText;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.inventory.Inventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.GameRules;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.BlockState;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/** World calls for social actions. Read positions only inside loaded chunks. */
final class SocialWorld {
    final BoryaEntity who;
    final ServerWorld level;
    final PlayerEntity player;

    SocialWorld(BoryaEntity who, Object player) {
        this.who = who;
        this.level = (ServerWorld)who.getEntityWorld();
        this.player = (PlayerEntity)player;
    }

    static SocialWorld visit(BoryaEntity who, UUID id) {
        return new SocialWorld(who, id == null ? null : who.getEntityWorld().getPlayerByUuid(id));
    }

    static SocialWorld visitor(BoryaEntity who, UUID owner) {
        PlayerEntity nearby = who.getEntityWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 6,
            e -> e instanceof PlayerEntity && e.isAlive() && !e.isSpectator() && !e.getUuid().equals(owner) && who.canSee(e));
        return new SocialWorld(who, nearby);
    }

    boolean raining() { return level.isRaining(); }

    static String dimension(BoryaEntity who) { return who.getEntityWorld().getRegistryKey().getValue().toString(); }
    static long position(BoryaEntity who) { return who.getBlockPos().asLong(); }
    static long day(BoryaEntity who) { return who.getEntityWorld().getTimeOfDay() / SocialLife.DAY; }
    static String name(BoryaEntity who, UUID id) {
        PlayerEntity p = who.getEntityWorld().getPlayerByUuid(id);
        return p == null ? "" : p.getName().getString();
    }

    boolean close(double range) {
        return player != null && player.isAlive() && !player.isSpectator() && player.getEntityWorld() == level
            && player.squaredDistanceTo(who) <= range * range && player.canSee(who);
    }

    UUID id() { return player.getUuid(); }
    void tell(String text) {
        player.sendMessage(new LiteralText(who.getName().getString() + " › " + text), false);
    }

    String held() { return itemId(player.getMainHandStack()); }
    String itemId(ItemStack item) { return Registry.ITEM.getId(item.getItem()).toString(); }
    boolean edible() { return Food.edible(player.getMainHandStack()); }
    boolean handEmpty() { return player.getMainHandStack().isEmpty(); }
    boolean offer() {
        ItemStack one = player.getMainHandStack().copy();
        one.setCount(1);
        return who.stow(one).isEmpty();
    }
    void consume() { if (!player.isCreative()) player.getMainHandStack().decrement(1); }
    double restores() { return Food.restores(player.getMainHandStack()); }

    long bed() { return who.bed().where() == null ? PersonalRoom.NONE : who.bed().where().asLong(); }
    boolean bedroom(long pos) {
        return BoryaBed.headboard(level, BlockPos.fromLong(pos)) && BoryaBed.inHome(who.home().primaryHome(), BlockPos.fromLong(pos));
    }

    long target() {
        HitResult hit = player.raycast(6, 1, false);
        return hit.getType() == HitResult.Type.BLOCK ? ((BlockHitResult)hit).getBlockPos().asLong() : PersonalRoom.NONE;
    }
    boolean loaded(long pos) { return level.isChunkLoaded(BlockPos.fromLong(pos)); }
    long offset(long pos, int x, int y, int z) { return BlockPos.fromLong(pos).add(x, y, z).asLong(); }
    double distance(long pos) { return who.getBlockPos().getSquaredDistance(BlockPos.fromLong(pos)); }
    int light(long pos) { return level.getLightLevel(BlockPos.fromLong(pos)); }
    String block(long pos) { return Registry.BLOCK.getId(level.getBlockState(BlockPos.fromLong(pos)).getBlock()).getPath(); }
    boolean door(long pos) { return level.getBlockState(BlockPos.fromLong(pos)).getBlock() instanceof DoorBlock; }
    boolean bedBlock(long pos) { return level.getBlockState(BlockPos.fromLong(pos)).getBlock() instanceof BedBlock; }
    boolean air(long pos) { return level.isAir(BlockPos.fromLong(pos)); }
    boolean solid(long pos) {
        BlockPos at = BlockPos.fromLong(pos);
        return !level.getBlockState(at).getCollisionShape(level, at).isEmpty();
    }
    boolean allowed(long pos) {
        return loaded(pos) && player != null && level.canPlayerModifyAt(player, BlockPos.fromLong(pos))
            && BoryaBed.inHome(who.home().primaryHome(), BlockPos.fromLong(pos));
    }
    // A SocialWorld is scoped to one synchronous action, including its slot scan.
    private Inventory box;
    private long checked;
    Inventory chest(long packed) {
        if (box != null && checked == packed) return box;
        checked = packed;
        box = null;
        BlockPos pos = BlockPos.fromLong(packed);
        if (!allowed(packed) || !HomeStorage.roomAccess(level, pos, who.home().primaryHome())) return null;
        Block block = level.getBlockState(pos).getBlock();
        if (!(block instanceof ChestBlock || block instanceof BarrelBlock)) return null;
        return box = level.getBlockEntity(pos) instanceof Inventory ? (Inventory)level.getBlockEntity(pos) : null;
    }
    long other(long pos) { return HomeStorage.other(level, BlockPos.fromLong(pos)).asLong(); }
    int size(Inventory chest) { return chest.size(); }
    ItemStack slot(Inventory chest, int index) { return chest.getStack(index); }
    boolean griefing() { return level.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING); }
    boolean place(Inventory chest, int index, long packed) {
        ItemStack stack = slot(chest, index);
        if (!(stack.getItem() instanceof BlockItem)) return false;
        BlockPos pos = BlockPos.fromLong(packed);
        BlockState state = ((BlockItem)stack.getItem()).getBlock().getDefaultState();
        if (!state.canPlaceAt(level, pos) || !level.isSpaceEmpty(new net.minecraft.util.math.Box(pos))) return false;
        ItemStack reserved = chest.removeStack(index, 1);
        if (reserved.isEmpty()) return false;
        boolean placed = level.setBlockState(pos, state, 3);
        if (!placed) {
            if (stack.isEmpty()) chest.setStack(index, reserved);
            else stack.increment(1);
        }
        chest.markDirty();
        return placed;
    }
    boolean storeOne(Inventory chest, int slot) {
        ItemStack one = player.getMainHandStack().copy();
        one.setCount(1);
        if (chest == null || !chest.getStack(slot).isEmpty() || !chest.isValid(slot, one)) return false;
        chest.setStack(slot, one);
        chest.markDirty();
        return true;
    }
}
