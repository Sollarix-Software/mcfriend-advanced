package net.donila.friend.task;
import net.donila.friend.platform.CompanionTag;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.BarrelBlock;
import net.donila.friend.home.BoryaBed;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.StemBlock;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.GameRules;

/** Restores a confirmed blast site from a bounded pre-explosion snapshot. */
public final class HomeRepair extends RepairRoutine<ServerWorld, PlayerEntity, ServerPlayerEntity, NbtCompound, BlockPos, Item, Inventory, BlockState> {
    @Override ServerWorld world(BoryaEntity who) { return HouseholdAccess.world(who); }
    @Override ServerPlayerEntity nearby(BoryaEntity who, double range) {
        PlayerEntity player = HouseholdChests.playerNearby(who, range);
        return player instanceof ServerPlayerEntity ? (ServerPlayerEntity) player : null;
    }
    @Override UUID id(PlayerEntity player) { return player.getUuid(); }
    @Override boolean sneaking(PlayerEntity player) { return player.isSneaking(); }
    @Override boolean propose(BoryaEntity who, ServerPlayerEntity player) { return who.answer2(McFriend.id("repair_offer"), player); }
    @Override void tell(PlayerEntity player, String key, boolean overlay, Object... args) {
        player.sendMessage(new TranslatableText(key, args), overlay);
    }
    @Override boolean loaded(ServerWorld world, Cell cell) { return world.isChunkLoaded(cell.pos); }
    @Override boolean air(ServerWorld world, Cell cell) { return world.getBlockState(cell.pos).isAir(); }
    static boolean intersects(BoryaEntity who, Cell next) { return who.getBoundingBox().intersects(new net.minecraft.util.math.Box(next.pos)); }
    static boolean occupied(BoryaEntity who, Cell next) {
        return !HouseholdAccess.world(who).getOtherEntities(null, new net.minecraft.util.math.Box(next.pos), entity -> entity instanceof LivingEntity).isEmpty();
    }

    public void save(NbtCompound tag) { writeRepair(new CompanionTag(tag)); }
    public void load(NbtCompound tag) { readRepair(new CompanionTag(tag)); }
    @Override CompanionTag wrap(NbtCompound tag) { return new CompanionTag(tag); }
    @Override NbtCompound unwrap(CompanionTag tag) { return tag.value(); }

    static final class Entries {
        private final NbtList list;
        Entries(CompanionTag repair, String key) { list = repair.value().getList(key, 10); }
        int size() { return list.size(); }
        CompanionTag at(int i) {
            NbtCompound cell = list.getCompound(i);
            return cell.contains("P", 4) ? new CompanionTag(cell) : null;
        }
    }

    public void recordBlast(BoryaEntity who, ServerWorld world, Map<BlockPos, BlockState> before) {
        blast(who, world, before);
    }

    boolean inZone(HomeMemory.Home home, BlockPos pos) { return inRepairZone(home, pos); }
    boolean empty(ServerWorld world, BlockPos pos) { return world.getBlockState(pos).isAir(); }
    long key(BlockPos pos) { return pos.asLong(); }
    boolean permitted(ServerWorld world, BlockPos pos, BlockState state) { return allowed(world, pos, state); }
    NbtCompound encode(BlockState state) { return NbtHelper.fromBlockState(state); }
    Cell repairCell(BlockPos pos, NbtCompound state) { return new Cell(pos, state); }
    Iterable<BlockPos> positions(int[] box) {
        return BlockPos.iterate(box[0], box[1], box[2], box[3], box[4], box[5]);
    }
    BlockState inspect(ServerWorld world, BlockPos pos) { return world.getBlockState(pos); }
    boolean sidestep(BoryaEntity who, ServerWorld world, Cell cell, int dx, int dy, int dz, int height) {
        BlockPos feet = cell.pos.add(dx, dy, dz);
        if (!world.isChunkLoaded(feet) || !Wood.mayStands(world, feet, height)) return false;
        walk.alongWillReach(who, feet, 0.4);
        return true;
    }
    BlockState replacement(ServerWorld world, Cell cell) {
        BlockState state = readState(cell.state);
        return state.getBlock() == null || state.getBlock() == Blocks.AIR ? null : state;
    }
    int slot(BoryaEntity who, BlockState state) { return BuildingRoutine.materialSlot(who, state.getBlock().asItem()); }
    boolean install(ServerWorld world, Cell cell, BlockState state) {
        return !state.isAir() && state.canPlaceAt(world, cell.pos) && world.setBlockState(cell.pos, state, 3);
    }
    void use(BoryaEntity who, int slot) {
        who.bag().removeStack(slot, 1);
        who.swingHand(Hand.MAIN_HAND);
    }
    String stateId(BlockState state) { return id(state); }

    @Override BlockPos unpack(long key) { return BlockPos.fromLong(key); }

    @Override boolean loadedKey(ServerWorld world, long key) {
        return world.isChunkLoaded(BlockPos.fromLong(key));
    }

    @Override boolean ground(Cell cell, HomeMemory.Home home) {
        return craterCell(blockOf(cell.state), cell.pos, home);
    }

    @Override boolean accessible(ServerWorld world, HomeMemory.Home home, PlayerEntity player, Cell cell) {
        return insideZone(world, home, cell.pos, player);
    }
    @Override boolean accessibleAt(ServerWorld world, HomeMemory.Home home, PlayerEntity player, BlockPos pos) {
        return insideZone(world, home, pos, player);
    }
    @Override boolean nearChest(BoryaEntity who) { return walk.alongWillReach(who, chestTarget, 1.8); }
    @Override Item material(Cell cell) { return itemOf(blockOf(cell.state)); }
    @Override Item carried(BoryaEntity who, int slot) { return HouseholdAccess.stack(who, slot).getItem(); }
    @Override boolean haveMaterial(BoryaEntity who, Item item) { return BuildingRoutine.materialSlot(who, item) >= 0; }
    @Override BlockPos findMaterials(BoryaEntity who, ServerWorld world) {
        return HouseholdChests.foundChest(who, world, stack -> missing.contains(stack.getItem()));
    }
    @Override boolean insideHome(HomeMemory.Home home, BlockPos pos) { return BoryaBed.inHome(home, pos); }
    @Override boolean trapped(ServerWorld world, BlockPos pos) { return Box.trapped(world, pos); }
    @Override boolean storage(ServerWorld world, BlockPos pos) {
        Block block = world.getBlockState(pos).getBlock();
        return block instanceof ChestBlock || block instanceof BarrelBlock;
    }
    @Override Inventory container(ServerWorld world, HomeMemory.Home home, BlockPos pos) { return Box.at(world, home, pos); }
    @Override int take(BoryaEntity who, Inventory box, Item item, int amount) {
        return HouseholdChests.takeFromBoxN(who, box, stack -> stack.getItem() == item, amount);
    }

    void corners(ServerWorld world, ServerPlayerEntity player) {
        world.spawnParticles(player, ParticleTypes.HAPPY_VILLAGER, false, minX, minY + 0.2, minZ, 3, 0.1, 0.1, 0.1, 0);
        world.spawnParticles(player, ParticleTypes.HAPPY_VILLAGER, false, maxX + 1, maxY + 0.2, maxZ + 1, 3, 0.1, 0.1, 0.1, 0);
    }

    void show(ServerWorld world, ServerPlayerEntity player, Cell cell) {
        world.spawnParticles(player, ParticleTypes.HAPPY_VILLAGER, false,
            cell.pos.getX() + 0.5, cell.pos.getY() + 0.65, cell.pos.getZ() + 0.5, 4, 0.2, 0.22, 0.2, 0);
    }

    @Override ServerPlayerEntity requester(ServerWorld world) {
        if (requester == null) return null;
        PlayerEntity player = world.getPlayerByUuid(requester);
        return player instanceof ServerPlayerEntity ? (ServerPlayerEntity) player : null;
    }

    @Override boolean canBuild(BoryaEntity who, PlayerEntity player) {
        return builderAllowed(who, player);
    }

    static boolean builderAllowed(BoryaEntity who, PlayerEntity player) {
        return BuildingRoutine.builder(player != null && player.isAlive() && !player.isSpectator() && !who.refusesHelp(player),
            () -> who.squaredDistanceTo(player), () -> who.getEntityWorld().getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING));
    }

    static boolean allowed(ServerWorld world, BlockPos pos, BlockState state) {
        return rebuildable(state.isAir(), () -> !state.getFluidState().isEmpty(), () -> itemOf(state.getBlock()) != null,
            state.getProperties(), property -> property.getName(), property -> state.get(property).toString(),
            () -> state.getBlock().hasBlockEntity() || world.getBlockEntity(pos) != null
                || state.getBlock() instanceof FarmlandBlock || state.getBlock() instanceof CropBlock || state.getBlock() instanceof StemBlock
                || state.isOf(Blocks.FARMLAND) || state.isOf(Blocks.CHEST) || state.isOf(Blocks.BARREL) || state.isOf(Blocks.TRAPPED_CHEST),
            () -> !state.getCollisionShape(world, pos).isEmpty() || state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK));
    }

    static boolean craterCell(Block block, BlockPos pos, HomeMemory.Home home) {
        return craterMaterial(terrain(block), pos.getY(), home);
    }

    static boolean terrain(Block block) {
        return block == Blocks.DIRT || block == Blocks.GRASS_BLOCK || block == Blocks.COARSE_DIRT || block == Blocks.PODZOL
            || block == Blocks.CLAY || block == Blocks.SAND || block == Blocks.RED_SAND || block == Blocks.GRAVEL
            || block == Blocks.STONE || block == Blocks.ANDESITE || block == Blocks.DIORITE || block == Blocks.GRANITE;
    }

    private static boolean insideZone(ServerWorld world, HomeMemory.Home home, BlockPos pos, PlayerEntity player) {
        if (!world.isChunkLoaded(pos) || !world.getWorldBorder().contains(pos) || !inRepairZone(home, pos)) return false;
        return player == null || world.canPlayerModifyAt(player, pos);
    }

    private static Item itemOf(Block block) {
        if (block == null || block.asItem() == Blocks.AIR.asItem()) return null;
        return block.asItem();
    }

    public static boolean inRepairZone(HomeMemory.Home home, BlockPos p) {
        return repairable(home, p.getX(), p.getY(), p.getZ());
    }

    private static String id(BlockState state) {
        Identifier key = Registry.BLOCK.getId(state.getBlock());
        return key == null ? "minecraft:air" : key.toString();
    }

    private static Block blockOf(NbtCompound state) {
        if (state == null) return null;
        String name = state.getString("Name");
        if (name.isEmpty()) name = state.getString("B");
        Identifier key = Identifier.tryParse(name);
        return key == null ? null : Registry.BLOCK.get(key);
    }

    private static BlockState readState(NbtCompound state) {
        if (state != null && state.contains("Name")) {
            BlockState restored = NbtHelper.toBlockState(state);
            if (!restored.isAir()) return restored;
        }
        Block block = blockOf(state);
        return block == null ? Blocks.AIR.getDefaultState() : block.getDefaultState();
    }

    static final class Cell {
        final BlockPos pos;
        final NbtCompound state;
        boolean done;
        boolean skip;

        Cell(BlockPos pos, NbtCompound state) {
            this.pos = pos;
            this.state = state;
        }
    }
}
