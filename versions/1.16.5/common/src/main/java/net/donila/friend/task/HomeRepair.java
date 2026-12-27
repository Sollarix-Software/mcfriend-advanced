package net.donila.friend.task;

import net.minecraft.block.ChestBlock;
import net.minecraft.block.BarrelBlock;
import net.donila.friend.home.BoryaBed;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.GameRules;

/** Restores a confirmed blast site from a bounded pre-explosion snapshot. */
public final class HomeRepair implements Task {
    static final int SNAPSHOT_LIMIT = 4096;
    static final int CRATER_DEPTH = 4;
    static final long OFFER_DURATION = 20 * 20L;
    static final long RETRY_DELAY = 20 * 30L;
    private final TowardTheChest walk = new TowardTheChest(16.0);
    private final Map<Long, NbtCompound> snapshot = new LinkedHashMap<>();
    private final List<Cell> crater = new ArrayList<>();
    private final List<Cell> structure = new ArrayList<>();
    private UUID requester;
    private boolean offered;
    private boolean accepted;
    private boolean paused;
    private boolean ci;
    private long reviewUntil;
    private long nextOffer;
    private long nextPlacement;
    private int minX, minY, minZ, maxX, maxY, maxZ;
    private int spent;
    private BlockPos chestTarget;

    public void offer(BoryaEntity who) {
        if (!(who.getEntityWorld() instanceof ServerWorld)) return;
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        long now = world.getTime();
        HomeMemory.Home home = who.home().home();
        if (ci || (accepted && !paused)) return;
        if (offered || paused) {
            ServerPlayerEntity player = requester(world);
            if (offered && reviewUntil <= 0L) reviewUntil = now + OFFER_DURATION;
            if (!ci && (!eligible(who, player) || (!paused && now >= reviewUntil))) {
                if (!paused && now >= reviewUntil) discard(now);
                else if (!paused) offered = false;
                return;
            }
            if (!paused && now % 10 == 0) mark(world, player);
            return;
        }
        if (home == null || now < nextOffer || now % 10 != 0) return;
        if (remaining() == 0 && (snapshot.isEmpty() || !detect(world, home, null))) return;
        PlayerEntity nearby = HouseholdChests.playerNearby(who, 12);
        if (!(nearby instanceof ServerPlayerEntity) || !eligible(who, (ServerPlayerEntity) nearby)) return;
        ServerPlayerEntity player = (ServerPlayerEntity) nearby;
        if (!who.answer2(McFriend.id("repair_offer"), player)) return;
        beginOffer(player.getUuid(), now);
        player.sendMessage(new TranslatableText("mcfriend.repair.offer", remaining()), false);
    }

    public boolean interact(BoryaEntity who, PlayerEntity player) {
        if (!offered && !paused && !accepted) return false;
        if (!player.getUuid().equals(requester) || !eligible(who, player)) return false;
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        long now = world.getTime();
        if (player.isSneaking()) {
            if (accepted) {
                paused = true;
                accepted = false;
                player.sendMessage(new TranslatableText("mcfriend.repair.paused", remaining()), true);
            } else {
                discard(now);
                player.sendMessage(new TranslatableText("mcfriend.repair.declined"), true);
            }
            return true;
        }
        if (paused) {
            if (!eligible(who, player)) return true;
            paused = false;
            accepted = true;
            reviewUntil = now + 20 * 180L;
            player.sendMessage(new TranslatableText("mcfriend.repair.resumed", remaining()), true);
            return true;
        }
        if (accepted) return true;
        if (now >= reviewUntil || !eligible(who, player) || remaining() == 0) {
            discard(now);
            player.sendMessage(new TranslatableText("mcfriend.repair.changed"), true);
        } else {
            accepted = true;
            offered = false;
            reviewUntil = now + 20 * 180L;
            spent = 0;
        }
        return true;
    }

    public void save(NbtCompound tag) {
        if (snapshot.isEmpty() && remaining() == 0) return;
        NbtCompound repair = new NbtCompound();
        repair.putBoolean("Offered", offered);
        repair.putBoolean("Accepted", accepted);
        repair.putBoolean("Paused", paused);
        repair.putBoolean("Ci", ci);
        repair.putLong("ReviewUntil", reviewUntil);
        repair.putInt("Spent", spent);
        repair.putIntArray("Bounds", new int[]{minX, minY, minZ, maxX, maxY, maxZ});
        if (requester != null) repair.putUuid("Who", requester);
        NbtList snap = new NbtList();
        snapshot.forEach((pos, id) -> {
            NbtCompound cell = new NbtCompound();
            cell.putLong("P", pos);
            cell.put("S", id);
            snap.add(cell);
        });
        repair.put("PendingBlast", snap);
        repair.put("Crater", writeCells(crater));
        repair.put("Structure", writeCells(structure));
        tag.put("HomeRepair", repair);
    }

    public void load(NbtCompound tag) {
        chestTarget = null;
        nextSearch = nextMissingReport = nextOffer = nextPlacement = 0L;
        missing.clear();
        snapshot.clear();
        crater.clear();
        structure.clear();
        offered = accepted = paused = ci = false;
        requester = null;
        spent = 0;
        if (!tag.contains("HomeRepair")) return;
        NbtCompound repair = tag.getCompound("HomeRepair");
        offered = repair.getBoolean("Offered");
        accepted = repair.getBoolean("Accepted");
        paused = repair.getBoolean("Paused");
        ci = Boolean.getBoolean("mcfriend.repairAcceptance") && repair.getBoolean("Ci");
        reviewUntil = repair.getLong("ReviewUntil");
        spent = repair.getInt("Spent");
        int[] bounds = repair.getIntArray("Bounds");
        if (bounds.length == 6) {
            minX = bounds[0]; minY = bounds[1]; minZ = bounds[2];
            maxX = bounds[3]; maxY = bounds[4]; maxZ = bounds[5];
        }
        if (repair.containsUuid("Who")) requester = repair.getUuid("Who");
        NbtList snap = repair.getList("PendingBlast", 10);
        for (int i = 0; i < snap.size() && i < SNAPSHOT_LIMIT; i++) {
            NbtCompound cell = snap.getCompound(i);
            if (!cell.contains("P", 4)) continue;
            NbtCompound state = readStateTag(cell);
            if (!state.getString("Name").isEmpty()) snapshot.putIfAbsent(cell.getLong("P"), state);
        }
        java.util.Set<Long> positions = new java.util.HashSet<>();
        readCells(repair.getList("Crater", 10), crater, positions);
        readCells(repair.getList("Structure", 10), structure, positions);
        if (remaining() == 0) {
            crater.clear();
            structure.clear();
            offered = accepted = paused = false;
            reviewUntil = 0L;
        } else if (accepted && reviewUntil <= 0L) {
            accepted = false;
            paused = remaining() > 0;
        } else if (accepted) {
            paused = false;
        }
    }

    public boolean captureCi(BoryaEntity who) {
        if (!(who.getEntityWorld() instanceof ServerWorld)) return false;
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        HomeMemory.Home home = who.home().home();
        if (home == null) return false;
        ci = true;
        capture(world, home);
        return !snapshot.isEmpty();
    }

    public boolean prepareCi(BoryaEntity who, ServerPlayerEntity player) {
        if (!(who.getEntityWorld() instanceof ServerWorld)) return false;
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        HomeMemory.Home home = who.home().home();
        if (home == null) return false;
        ci = true;

        if (remaining() == 0 && !detect(world, home, player)) return false;
        beginOffer(player == null ? who.getUuid() : player.getUuid(), world.getTime());
        return true;
    }

    public boolean acceptCi(BoryaEntity who) {
        if (remaining() == 0) return false;
        ci = true;
        accepted = true;
        offered = false;
        paused = false;
        reviewUntil = who.getEntityWorld().getTime() + 20 * 180L;
        spent = 0;
        return true;
    }

    public void pauseCi() {
        if (accepted || offered) {
            paused = true;
            accepted = false;
        }
    }

    public boolean resumeCi(BoryaEntity who) {
        if (!paused || remaining() == 0) return false;
        paused = false;
        accepted = true;
        reviewUntil = who.getEntityWorld().getTime() + 20 * 180L;
        return true;
    }

    public String status() {
        return "remaining=" + remaining()
            + " crater=" + open(crater)
            + " structure=" + open(structure)
            + " spent=" + spent
            + " accepted=" + accepted
            + " paused=" + paused
            + " bounds=" + minX + "," + minY + "," + minZ + ":" + maxX + "," + maxY + "," + maxZ;
    }

    // Let repairs draw exactly the requested amount before idle stock collection resumes.
    boolean defersRestock(long now) {
        return offered || accepted || (spent > 0 && now < nextOffer);
    }

    public int remaining() {
        return open(crater) + open(structure);
    }

    @Override public String name() { return "чинит дом"; }
    @Override public int rank() { return 14; }
    @Override public boolean claims(BoryaEntity who) { return accepted && !paused && remaining() > 0; }

    @Override
    public void begin(BoryaEntity who) {
        long now = who.getEntityWorld().getTime();
        walk.anew(now);
        nextPlacement = now + 20;
        chestTarget = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        long now = world.getTime();
        HomeMemory.Home home = who.home().home();
        PlayerEntity player = ci ? null : requester(world);
        if (accepted && reviewUntil <= 0L) reviewUntil = now + 20 * 180L;
        if (home == null || (!ci && !eligible(who, player)) || now >= reviewUntil) {
            if (!ci) {
                accepted = false;
                paused = remaining() > 0;
            }
            return;
        }
        prune(world);
        if (remaining() == 0) {
            finish(who, player);
            return;
        }
        if (chestTarget != null) {
            fetch(who, world, player, now);
            return;
        }
        Cell next = pick(world, structure);
        boolean craterPass = false;
        if (next == null) {
            next = pick(world, crater);
            craterPass = next != null;
        }
        if (next == null) {
            if (needsChest(who, world)) return;
            reportMissing(player, now);
            return;
        }
        double dx = who.getX() - next.pos.getX() - 0.5;
        double dy = who.getY() + 1.0 - next.pos.getY() - 0.5;
        double dz = who.getZ() - next.pos.getZ() - 0.5;
        if (dx * dx + dy * dy + dz * dz > 30.25 && !walk.alongWillReach(who, next.pos, 1.8)) {
            if (walk.notLeftPlace(now)) next.skip = true;
            return;
        }
        if (who.getBoundingBox().intersects(new net.minecraft.util.math.Box(next.pos))) {
            // Skipping our own occupied cell forever leaves the last wall or crater unfinished.
            if (now >= nextPlacement) {
                if (!stepAside(who, world, next.pos, now)) next.skip = true;
                nextPlacement = now + 20;
            }
            return;
        }
        walk.stop(who);
        if (now < nextPlacement) return;
        if (!world.getOtherEntities(null, new net.minecraft.util.math.Box(next.pos), entity -> entity instanceof LivingEntity).isEmpty()) {
            next.skip = true;
            return;
        }
        place(who, world, player, next, craterPass);
    }

    private boolean stepAside(BoryaEntity who, ServerWorld world, BlockPos blocked, long now) {
        int height = (int) Math.ceil(who.getHeight());
        int y = who.getBlockPos().getY() - blocked.getY();
        // Rotate the first candidate if a route turns out to be unreachable.
        for (int i = 0; i < 4; i++) {
            int direction = (int) ((now / 20 + i) & 3);
            int dx = direction == 0 ? 2 : direction == 1 ? -2 : 0;
            int dz = direction == 2 ? 2 : direction == 3 ? -2 : 0;
            for (int j = 0; j < 3; j++) {
                BlockPos feet = blocked.add(dx, y + (j == 0 ? 0 : j == 1 ? 1 : -1), dz);
                if (world.isChunkLoaded(feet) && Wood.mayStands(world, feet, height)) {
                    walk.alongWillReach(who, feet, 0.4);
                    return true;
                }
            }
        }
        return false;
    }

    @Override public boolean done(BoryaEntity who) { return !accepted || paused; }

    @Override
    public void end(BoryaEntity who) {
        walk.stop(who);
        chestTarget = null;
    }

    public void recordBlast(BoryaEntity who, ServerWorld world, Map<BlockPos, BlockState> before) {
        HomeMemory.Home home = who.home().home();
        if (home == null) return;
        // A paused cell will be confirmed again on resume. New positions need a separate offer.
        java.util.Set<BlockPos> pausedPositions = new java.util.HashSet<>();
        if (paused) {
            for (Cell cell : structure) if (!cell.done) pausedPositions.add(cell.pos);
            for (Cell cell : crater) if (!cell.done) pausedPositions.add(cell.pos);
        }
        java.util.Set<BlockPos> changed = new java.util.HashSet<>();
        List<Cell> replacements = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> entry : before.entrySet()) {
            BlockPos pos = entry.getKey();
            if (!inRepairZone(home, pos) || !world.getBlockState(pos).isAir()) continue;
            // Even an excluded block (e.g. a chest) invalidates the older wall here.
            changed.add(pos);
            snapshot.remove(pos.asLong());
            BlockState state = entry.getValue();
            if (!allowed(world, pos, state)) continue;
            if (pausedPositions.contains(pos)) {
                replacements.add(new Cell(pos, NbtHelper.fromBlockState(state)));
            } else if (snapshot.size() < SNAPSHOT_LIMIT) {
                snapshot.put(pos.asLong(), NbtHelper.fromBlockState(state));
            }
        }
        if (changed.isEmpty()) return;
        structure.removeIf(cell -> changed.contains(cell.pos));
        crater.removeIf(cell -> changed.contains(cell.pos));
        for (Cell cell : replacements) {
            if (craterCell(blockOf(cell.state), cell.pos, home)) crater.add(cell);
            else structure.add(cell);
        }
        if (!replacements.isEmpty()) crater.sort(java.util.Comparator.comparingInt(c -> c.pos.getY()));
        chestTarget = null;
        if (remaining() == 0) {
            structure.clear();
            crater.clear();
            accepted = offered = paused = false;
            requester = null;
        }
    }

    // Only the synthetic CI scenarios simulate damage with setblock.
    private void capture(ServerWorld world, HomeMemory.Home home) {
        snapshot.clear();
        int[] box = homeBox(home);
        for (BlockPos pos : BlockPos.iterate(box[0], box[1], box[2], box[3], box[4], box[5])) {
            if (snapshot.size() >= SNAPSHOT_LIMIT) break;
            if (!world.isChunkLoaded(pos) || !inRepairZone(home, pos)) continue;
            BlockState state = world.getBlockState(pos);
            if (!allowed(world, pos, state)) continue;
            snapshot.put(pos.asLong(), NbtHelper.fromBlockState(state));
        }
    }

    private boolean detect(ServerWorld world, HomeMemory.Home home, PlayerEntity player) {
        crater.clear();
        structure.clear();
        minX = minY = minZ = Integer.MAX_VALUE;
        maxX = maxY = maxZ = Integer.MIN_VALUE;
        for (Map.Entry<Long, NbtCompound> entry : snapshot.entrySet()) {
            BlockPos pos = BlockPos.fromLong(entry.getKey());
            if (!insideZone(world, home, pos, player)) continue;
            if (!world.isAir(pos)) continue;
            BlockState saved = readState(entry.getValue());
            Block block = saved.getBlock();
            if (block == null || block == Blocks.AIR) continue;
            Cell cell = new Cell(pos.toImmutable(), entry.getValue());
            if (craterCell(block, pos, home)) crater.add(cell);
            else structure.add(cell);
            include(pos);
        }
        snapshot.keySet().removeIf(key -> world.isChunkLoaded(BlockPos.fromLong(key)));
        crater.sort(java.util.Comparator.comparingInt((Cell c) -> c.pos.getY()));
        return remaining() > 0;
    }

    private void prune(ServerWorld world) {
        pruneList(world, crater);
        pruneList(world, structure);
    }

    private void pruneList(ServerWorld world, List<Cell> cells) {
        for (Cell cell : cells) {
            if (cell.done) continue;
            if (!world.isChunkLoaded(cell.pos)) continue;
            if (!inBounds(cell.pos)) {
                cell.done = true;
                continue;
            }
            BlockState now = world.getBlockState(cell.pos);
            if (!world.isAir(cell.pos)) cell.done = true;
        }
    }

    private Cell pick(ServerWorld world, List<Cell> cells) {
        for (Cell cell : cells) {
            if (cell.done || cell.skip || !world.isChunkLoaded(cell.pos)) continue;
            BlockState now = world.getBlockState(cell.pos);
            if (!world.isAir(cell.pos)) {
                cell.done = true;
                continue;
            }
            return cell;
        }
        for (Cell cell : cells) cell.skip = false;
        return null;
    }

    private void place(BoryaEntity who, ServerWorld world, PlayerEntity player, Cell cell, boolean craterPass) {
        HomeMemory.Home home = who.home().home();
        if (home == null || !insideZone(world, home, cell.pos, player) || !inBounds(cell.pos)) {
            cell.done = true;
            return;
        }
        BlockState current = world.getBlockState(cell.pos);
        if (!world.isAir(cell.pos)) {
            cell.done = true;
            return;
        }
        BlockState state = readState(cell.state);
        Block block = state.getBlock();
        if (block == null || block == Blocks.AIR) {
            cell.done = true;
            return;
        }
        Item item = block.asItem();
        int slot = materialSlot(who, item);
        if (slot < 0) {
            if (!needsChest(who, world)) cell.skip = true;
            return;
        }
        if (state.isAir() || !state.canPlaceAt(world, cell.pos) || !world.setBlockState(cell.pos, state, 3)) {
            cell.skip = true;
            return;
        }
        who.bag().removeStack(slot, 1);
        who.swingHand(Hand.MAIN_HAND);
        cell.done = true;
        spent++;
        nextPlacement = world.getTime() + 12;
        walk.anew(world.getTime());
        McFriend.LOGGER.info("Боря: ремонт — поставил {} в {} ({})", id(state), cell.pos.toShortString(), craterPass ? "воронка" : "стена");
        if (remaining() == 0) finish(who, player);
    }

    private long nextSearch;
    private long nextMissingReport;
    private int highlightIndex;
    private final java.util.Set<Item> missing = new java.util.HashSet<>();

    private boolean needsChest(BoryaEntity who, ServerWorld world) {
        if (world.getTime() < nextSearch) return false;
        nextSearch = world.getTime() + 40L;
        missing.clear();
        for (Cell cell : structure) if (!cell.done) missing.add(itemOf(blockOf(cell.state)));
        for (Cell cell : crater) if (!cell.done) missing.add(itemOf(blockOf(cell.state)));
        missing.removeIf(item -> item == null || materialSlot(who, item) >= 0);
        if (missing.isEmpty()) return false;
        chestTarget = HouseholdChests.foundChest(who, world, stack -> missing.contains(stack.getItem()));
        return chestTarget != null;
    }

    private void fetch(BoryaEntity who, ServerWorld world, PlayerEntity player, long now) {
        HomeMemory.Home home = who.home().home();
        if (home == null || !insideZone(world, home, chestTarget, player)) {
            chestTarget = null;
            walk.stop(who);
            return;
        }
        if (!walk.alongWillReach(who, chestTarget, 1.8)) {
            if (walk.notLeftPlace(now)) chestTarget = null;
            return;
        }
        walk.stop(who);
        Block block = world.getBlockState(chestTarget).getBlock();
        if (BoryaBed.inHome(home, chestTarget) && !Box.trapped(world, chestTarget)
            && (block instanceof ChestBlock || block instanceof BarrelBlock) && (ci || HouseholdChests.mayWork(who))) {
            Inventory box = Box.at(world, chestTarget);
            if (box != null) {
                // Recount only actionable cells on arrival. Access and bag contents may have changed.
                Map<Item, Integer> demand = new LinkedHashMap<>();
                for (List<Cell> cells : java.util.Arrays.asList(structure, crater)) {
                    for (Cell cell : cells) {
                        if (cell.done || !insideZone(world, home, cell.pos, player)) continue;
                        Item item = itemOf(blockOf(cell.state));
                        if (missing.contains(item)) demand.merge(item, 1, Integer::sum);
                    }
                }
                for (int i = 0; i < who.bag().size(); i++) {
                    net.minecraft.item.ItemStack stack = who.bag().getStack(i);
                    demand.computeIfPresent(stack.getItem(), (item, count) -> count - stack.getCount());
                }
                int budget = 16;
                for (Map.Entry<Item, Integer> entry : demand.entrySet()) {
                    Item item = entry.getKey();
                    int need = entry.getValue();
                    if (need <= 0) continue;
                    budget -= HouseholdChests.takeFromBoxN(who, box, stack -> stack.getItem() == item, Math.min(need, budget));
                    if (budget <= 0) break;
                }
            }
        }
        chestTarget = null;
        walk.anew(now);
    }

    private void reportMissing(PlayerEntity player, long now) {
        if (player != null && now >= nextMissingReport) {
            nextMissingReport = now + 80;
            player.sendMessage(new TranslatableText("mcfriend.repair.remaining", remaining()), true);
        }
    }

    private void finish(BoryaEntity who, PlayerEntity player) {
        accepted = false;
        offered = false;
        paused = false;
        structure.clear();
        crater.clear();
        chestTarget = null;
        nextOffer = who.getEntityWorld().getTime() + RETRY_DELAY;
        if (player != null) player.sendMessage(new TranslatableText("mcfriend.repair.done", spent), true);
        McFriend.LOGGER.info("Боря: ремонт — закончил, блоков {}", spent);
    }

    private void beginOffer(UUID who, long now) {
        requester = who;
        offered = true;
        accepted = false;
        paused = false;
        reviewUntil = now + OFFER_DURATION;
    }

    private void discard(long now) {
        offered = false;
        accepted = false;
        paused = false;
        crater.clear();
        structure.clear();
        requester = null;
        nextOffer = now + RETRY_DELAY;
    }

    private void mark(ServerWorld world, ServerPlayerEntity player) {
        if (player == null) return;
        int total = structure.size() + crater.size();
        for (int n = 0; n < Math.min(32, total); n++) {
            highlightIndex %= total;
            Cell cell = highlightIndex < structure.size() ? structure.get(highlightIndex) : crater.get(highlightIndex - structure.size());
            show(world, player, cell);
            highlightIndex++;
        }
        world.spawnParticles(player, ParticleTypes.HAPPY_VILLAGER, false, minX, minY + 0.2, minZ, 3, 0.1, 0.1, 0.1, 0);
        world.spawnParticles(player, ParticleTypes.HAPPY_VILLAGER, false, maxX + 1, maxY + 0.2, maxZ + 1, 3, 0.1, 0.1, 0.1, 0);
    }

    private static void show(ServerWorld world, ServerPlayerEntity player, Cell cell) {
        if (cell.done) return;
        world.spawnParticles(player, ParticleTypes.HAPPY_VILLAGER, false,
            cell.pos.getX() + 0.5, cell.pos.getY() + 0.65, cell.pos.getZ() + 0.5, 4, 0.2, 0.22, 0.2, 0);
    }

    private ServerPlayerEntity requester(ServerWorld world) {
        if (requester == null) return null;
        PlayerEntity player = world.getPlayerByUuid(requester);
        return player instanceof ServerPlayerEntity ? (ServerPlayerEntity) player : null;
    }

    private static boolean eligible(BoryaEntity who, PlayerEntity player) {
        return player != null && player.isAlive() && !player.isSpectator() && !who.refusesHelp(player)
            && who.squaredDistanceTo(player) <= 144 && HouseholdChests.mayWork(who) && !who.enemy().alert() && !who.hasBagOverflow()
            && who.getEntityWorld().getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING);
    }

    static boolean allowed(ServerWorld world, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty() || itemOf(state.getBlock()) == null) return false;
        // Exclude multipart and stacked states that cannot be rebuilt from a single item.
        for (net.minecraft.state.property.Property<?> property : state.getProperties()) {
            String name = property.getName();
            if ("part".equals(name) || "hinge".equals(name) || "candles".equals(name) || "eggs".equals(name)
                || "pickles".equals(name) || "layers".equals(name) || "flower_amount".equals(name)
                || ("type".equals(name) && "double".equals(state.get(property).toString()))
                || ("half".equals(name) && ("upper".equals(state.get(property).toString()) || "lower".equals(state.get(property).toString())))) return false;
        }
        if (state.getBlock().hasBlockEntity() || world.getBlockEntity(pos) != null) return false;
        if (state.getBlock() instanceof FarmlandBlock || state.getBlock() instanceof CropBlock || state.getBlock() instanceof StemBlock) return false;
        if (state.isOf(Blocks.FARMLAND) || state.isOf(Blocks.CHEST) || state.isOf(Blocks.BARREL) || state.isOf(Blocks.TRAPPED_CHEST)) return false;
        return !state.getCollisionShape(world, pos).isEmpty() || state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK);
    }

    static boolean craterCell(Block block, BlockPos pos, HomeMemory.Home home) {
        return terrain(block) && pos.getY() < home.lower();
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

    private boolean inBounds(BlockPos pos) {
        return pos.getX() >= minX && pos.getX() <= maxX && pos.getY() >= minY && pos.getY() <= maxY
            && pos.getZ() >= minZ && pos.getZ() <= maxZ;
    }

    private void include(BlockPos pos) {
        minX = Math.min(minX, pos.getX());
        minY = Math.min(minY, pos.getY());
        minZ = Math.min(minZ, pos.getZ());
        maxX = Math.max(maxX, pos.getX());
        maxY = Math.max(maxY, pos.getY());
        maxZ = Math.max(maxZ, pos.getZ());
    }

    private static int[] homeBox(HomeMemory.Home home) {
        float[] xs = home.cornerX();
        float[] zs = home.cornerZ();
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (int i = 0; i < xs.length; i++) {
            minX = Math.min(minX, (int) Math.floor(xs[i]));
            maxX = Math.max(maxX, (int) Math.ceil(xs[i]));
            minZ = Math.min(minZ, (int) Math.floor(zs[i]));
            maxZ = Math.max(maxZ, (int) Math.ceil(zs[i]));
        }
        if (xs.length < 3) {
            minX = (int) Math.floor(home.x()) - 8;
            maxX = (int) Math.ceil(home.x()) + 8;
            minZ = (int) Math.floor(home.z()) - 8;
            maxZ = (int) Math.ceil(home.z()) + 8;
        }
        return new int[]{minX, home.lower() - CRATER_DEPTH, minZ, maxX, home.top(), maxZ};
    }

    private static int open(List<Cell> cells) {
        int n = 0;
        for (Cell cell : cells) if (!cell.done) n++;
        return n;
    }

    private static Item itemOf(Block block) {
        if (block == null || block.asItem() == Blocks.AIR.asItem()) return null;
        return block.asItem();
    }

    private static int materialSlot(BoryaEntity who, Item item) {
        if (item == null) return -1;
        for (int slot = 0; slot < who.bag().size(); slot++) {
            if (who.bag().getStack(slot).getItem() == item) return slot;
        }
        return -1;
    }

    public static boolean inRepairZone(HomeMemory.Home home, BlockPos p) {
        if (p.getY() < home.lower() - CRATER_DEPTH || p.getY() > home.top()) return false;
        float[] x = home.cornerX();
        float[] z = home.cornerZ();
        int n = x.length;
        double px = p.getX() + 0.5;
        double pz = p.getZ() + 0.5;
        if (n < 3) return Math.abs(px - home.x()) <= 8 && Math.abs(pz - home.z()) <= 8;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            if ((x[j] - x[i]) * (pz - z[i]) - (z[j] - z[i]) * (px - x[i]) < -1.0E-9) return false;
        }
        return true;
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

    private static NbtCompound readStateTag(NbtCompound cell) {
        if (cell.contains("S", 10) && !cell.getCompound("S").getString("Name").isEmpty()) {
            return cell.getCompound("S");
        }
        NbtCompound state = new NbtCompound();
        state.putString("Name", cell.getString("B"));
        return state;
    }

    private static NbtList writeCells(List<Cell> cells) {
        NbtList list = new NbtList();
        for (Cell cell : cells) {
            NbtCompound tag = new NbtCompound();
            tag.putLong("P", cell.pos.asLong());
            tag.put("S", cell.state);
            tag.putBoolean("D", cell.done);
            list.add(tag);
        }
        return list;
    }

    private static void readCells(NbtList list, List<Cell> cells, java.util.Set<Long> positions) {
        for (int i = 0; i < list.size() && i < SNAPSHOT_LIMIT && positions.size() < SNAPSHOT_LIMIT; i++) {
            NbtCompound tag = list.getCompound(i);
            if (!tag.contains("P", 4)) continue;
            NbtCompound state = readStateTag(tag);
            if (state.getString("Name").isEmpty() || !positions.add(tag.getLong("P"))) continue;
            Cell cell = new Cell(BlockPos.fromLong(tag.getLong("P")), state);
            cell.done = tag.getBoolean("D");
            cells.add(cell);
        }
    }

    private static final class Cell {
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
