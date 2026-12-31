package net.donila.friend.task;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.skills.FriendshipLoot;
import net.minecraft.world.entity.item.ItemEntity;
import net.donila.friend.home.BoryaBed;
import net.minecraft.core.Direction;
import net.donila.friend.McFriend;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class ConservationAcceptance {
    static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-000000000167");

    private static void temporaryBlocks(ServerLevel level) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var feet = level.getSharedSpawnPos().above(27);
        var before = level.getBlockState(feet);
        require(before.isAir(), "pillar fixture needs air");
        try {
            who.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
            who.setOnGround(true);
            who.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.DIRT, 2));
            var pillar = Pillar.up(who, level, 1);
            require(pillar != null && pillar.building3(who, level), "start pillar jump");
            who.moveTo(feet.getX() + 0.5, feet.getY() + 1, feet.getZ() + 0.5, 0, 0);
            require(pillar.building3(who, level) && pillar.ready() && who.ownsBurrowBlock(feet)
                    && level.getBlockState(feet).is(Blocks.DIRT) && Burrow.block(who) == 1, "pay for pillar");
            var nether = java.util.Objects.requireNonNull(level.getServer().getLevel(net.minecraft.world.level.Level.NETHER));
            var other = java.util.Objects.requireNonNull(ModEntities.BORYA.create(nether));
            require(!pillar.building3(other, nether) && pillar.takesApart(other, nether),
                    "old pillar reused across dimensions");
            who.burrowOpens(List.of(feet));
            level.setBlock(feet, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
            who.setOnGround(true);
            require(pillar.takesApart(who, level), "pillar kept digging a replacement");
            require(Burrow.opens2(who, level, pillar) && who.burrowOpens().isEmpty(), "burrow kept a replacement");
            require(level.getBlockState(feet).is(Blocks.DIAMOND_BLOCK) && Burrow.block(who) == 1,
                    "foreign replacement removed or refunded");
            System.out.println("CI_TEMPORARY_BLOCKS_OK");
        } finally {
            level.setBlock(feet, before, 3);
        }
    }

    private static void repairHighlight(ServerLevel level) {
        var profile = new com.mojang.authlib.GameProfile(OWNER, "Viewer");
        var viewer = new net.minecraft.server.level.ServerPlayer(level.getServer(), level, profile,
                net.minecraft.server.level.ClientInformation.createDefault());
        viewer.moveTo(8, 100, 8, 0, 0);
        int[] packets = {0};
        // Count actual server sends without forwarding thousands of particles to a client.
        viewer.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(level.getServer(),
                new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),
                viewer, net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false)) {
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet) {
                if (packet instanceof net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket) packets[0]++;
            }
        };
        var repair = new HomeRepair();
        var root = new CompoundTag();
        var plan = new CompoundTag();
        root.put("HomeRepair", plan);
        plan.putIntArray("Bounds", new int[]{0, 92, 0, 15, 107, 15});
        var cells = new net.minecraft.nbt.ListTag();
        for (var pos : net.minecraft.core.BlockPos.betweenClosed(0, 92, 0, 15, 107, 15)) {
            var cell = new CompoundTag();
            cell.putLong("P", pos.asLong());
            cell.putString("B", "minecraft:stone");
            cells.add(cell);
        }
        plan.put("Structure", cells);
        repair.load(root);
        long[] full = new long[21], batch = new long[21];
        for (int i = 0; i < full.length; i++) {
            packets[0] = 0;
            long start = System.nanoTime();
            repair.mark(level, viewer, HomeRepair.SNAPSHOT_LIMIT);
            full[i] = System.nanoTime() - start;
            require(packets[0] == 4098, "full highlight packet count");
            packets[0] = 0;
            start = System.nanoTime();
            repair.mark(level, viewer);
            batch[i] = System.nanoTime() - start;
            require(packets[0] == 34 && repair.remaining() == 4096, "bounded highlight mutated plan");
        }
        java.util.Arrays.sort(full);
        java.util.Arrays.sort(batch);
        System.out.println("CI_REPAIR_HIGHLIGHT_OK full=4098 batch=34 medianNs=" + full[10] + "/" + batch[10]);
    }

    private static void repairLoad() {
        var repair = new HomeRepair();
        var root = new CompoundTag();
        var plan = new CompoundTag();
        plan.putBoolean("Accepted", true);
        plan.putLong("ReviewUntil", 2000L);
        root.put("HomeRepair", plan);
        repair.load(root);
        var empty = new CompoundTag();
        repair.save(empty);
        require(!empty.contains("HomeRepair") && repair.remaining() == 0 && !repair.defersRestock(0L), "empty repair stayed active");

        var pending = new net.minecraft.nbt.ListTag();
        var noPosition = new CompoundTag();
        noPosition.putString("B", "minecraft:stone");
        pending.add(noPosition);
        plan.put("PendingBlast", pending);
        var crater = new net.minecraft.nbt.ListTag();
        var broken = new CompoundTag();
        broken.putLong("P", 17L);
        crater.add(broken);
        var valid = broken.copy();
        valid.putString("B", "minecraft:stone");
        crater.add(valid);
        plan.put("Crater", crater);
        var structure = new net.minecraft.nbt.ListTag();
        structure.add(valid.copy());
        for (int i = 0; i < HomeRepair.SNAPSHOT_LIMIT + 10; i++) {
            var cell = valid.copy();
            cell.putLong("P", 100L + i);
            structure.add(cell);
        }
        plan.put("Structure", structure);
        for (int cycle = 0; cycle < 2; cycle++) {
            repair.load(root);
            require(repair.remaining() == HomeRepair.SNAPSHOT_LIMIT, "repair plan size or duplicate");
            root = new CompoundTag();
            repair.save(root);
            var saved = root.getCompound("HomeRepair");
            require(saved.getList("PendingBlast", 10).isEmpty(), "missing position became the origin");
            var cells = saved.getList("Crater", 10);
            require(cells.size() == 1 && cells.getCompound(0).getLong("P") == 17L
                    && "minecraft:stone".equals(cells.getCompound(0).getCompound("S").getString("Name")),
                    "invalid cell displaced a valid repair");
            require(saved.getList("Structure", 10).getCompound(0).getLong("P") == 100L,
                    "same block in crater and structure");
        }
        System.out.println("CI_REPAIR_RECOVERY_OK");
    }

    private static void portalOwner(ServerLevel level) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var visitor = new net.minecraft.server.level.ServerPlayer(level.getServer(), level,
                new com.mojang.authlib.GameProfile(UUID.randomUUID(), "Visitor"),
                net.minecraft.server.level.ClientInformation.createDefault());
        var owner = new net.minecraft.server.level.ServerPlayer(level.getServer(), level,
                new com.mojang.authlib.GameProfile(OWNER, "Leader"),
                net.minecraft.server.level.ClientInformation.createDefault());
        var pos = level.getSharedSpawnPos().east(14).above(15);
        who.moveTo(pos.getX(), pos.getY(), pos.getZ(), 0, 0);
        visitor.moveTo(pos.getX() + 1, pos.getY(), pos.getZ(), 0, 0);
        owner.moveTo(pos.getX() + 4, pos.getY(), pos.getZ(), 0, 0);
        var portal = who.otherWorld();
        level.players().add(visitor);
        level.players().add(owner);
        try {
            portal.follow(who, OWNER);
            // A saved follow target alone must not grant control of an unclaimed household.
            if (net.donila.friend.entity.SharedAccess.unclaimed(who)) {
                portal.youCrossed(who, OWNER, OtherWorld.World.TOP, OtherWorld.World.HELL);
                require(!portal.homeOnFoot() && who.switched("ходить за мной"), "unclaimed portal trip");
            }
            require(net.donila.friend.entity.SharedAccess.claim(who, OWNER), "portal leader owns the home");
            for (var destination : new OtherWorld.World[]{OtherWorld.World.HELL, OtherWorld.World.EDGE}) {
                portal.youCrossed(who, visitor.getUUID(), OtherWorld.World.TOP, destination);
                require(who.switched("ходить за мной") && pos.equals(who.blockPosition()), "visitor cannot send companion home");
            }
            portal.youCrossed(who, OWNER, OtherWorld.World.TOP, OtherWorld.World.HELL);
            require(portal.homeOnFoot() && !who.switched("ходить за мной"), "leader departure");
            CompoundTag tag = new CompoundTag();
            portal.save(tag);
            portal.load(tag);
            who.tickCount = 10;
            portal.youCrossed(who, visitor.getUUID(), OtherWorld.World.HELL, OtherWorld.World.TOP);
            portal.tick(who);
            require(portal.homeOnFoot() && !who.switched("ходить за мной"), "visitor cannot resume following");
            portal.youCrossed(who, OWNER, OtherWorld.World.HELL, OtherWorld.World.TOP);
            portal.tick(who);
            require(who.switched("ходить за мной") && owner.blockPosition().equals(who.behindMePlace())
                    && !portal.canFollow(visitor.getUUID()), "resume with leader even when visitor is closer");
        } finally {
            level.players().remove(owner);
            level.players().remove(visitor);
            portal.release2(who);
        }
        McFriend.LOGGER.info("CI_PORTAL_OWNER_OK");
    }

    private static void climateRecipient(ServerLevel level) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var creative = new net.minecraft.server.level.ServerPlayer(level.getServer(), level,
                new com.mojang.authlib.GameProfile(UUID.randomUUID(), "Builder"),
                net.minecraft.server.level.ClientInformation.createDefault()) {
            @Override public boolean isCreative() { return true; }
        };
        var survival = new net.minecraft.server.level.ServerPlayer(level.getServer(), level,
                new com.mojang.authlib.GameProfile(OWNER, "Traveller"),
                net.minecraft.server.level.ClientInformation.createDefault());
        who.moveTo(0, 120, 0, 0, 0);
        creative.moveTo(1, 120, 0, 0, 0);
        survival.moveTo(7, 120, 0, 0, 0);
        level.players().add(creative);
        level.players().add(survival);
        try {
            require(ToughAsNails.recipient(who, java.util.Map.of()) == survival, "creative player cannot mask survival");
            require(ToughAsNails.recipient(who, java.util.Map.of(OWNER, 1L)) == null, "respect reminder cooldown");
            who.setOwnerId(creative.getUUID());
            require(ToughAsNails.recipient(who, java.util.Map.of()) == null, "personal companion ignores other players");
        } finally {
            level.players().remove(creative);
            level.players().remove(survival);
        }
        McFriend.LOGGER.info("CI_CLIMATE_RECIPIENT_OK");
    }

    private static void cancelPickaxe(ServerLevel level) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var destination = level.getSharedSpawnPos().above(2);
        var mine = who.ownMine();
        long now = level.getGameTime();
        who.flip("ходить за мной", true);
        who.behindMeFromHere(destination, now);
        mine.waitForPickaxe(OWNER, now, OwnMine.Goal.DIAMOND);
        require(!who.switched("ходить за мной"), "following paused while waiting for pickaxe");
        require(!mine.finish(who, UUID.randomUUID()) && mine.awaitingPickaxe(), "only requester can cancel");
        require(mine.finish(who, OWNER) && who.switched("ходить за мной"), "follow restored on cancellation");
        require(destination.equals(who.behindMePlace()) && now == who.behindMeWith(), "follow destination restored");
        mine.waitForPickaxe(OWNER, now, OwnMine.Goal.DIAMOND);
        who.tickCount = 20;
        mine.tick(who);
        require(!mine.awaitingPickaxe() && who.switched("ходить за мной")
                && destination.equals(who.behindMePlace()), "missing requester cancels preparation");
        who.flip("ходить за мной", false);
        mine.waitForPickaxe(OWNER, now, OwnMine.Goal.DIAMOND);
        require(mine.finish(who, OWNER) && !who.switched("ходить за мной"), "idle companion stays idle");
        McFriend.LOGGER.info("CI_CANCEL_PICKAXE_OK");
    }

    private static void occupiedOre(ServerLevel level) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var player = new net.minecraft.server.level.ServerPlayer(level.getServer(), level,
                new com.mojang.authlib.GameProfile(OWNER, "Miner"),
                net.minecraft.server.level.ClientInformation.createDefault());
        var pos = level.getSharedSpawnPos().above(27);
        var original = level.getBlockState(pos);
        var ore = Blocks.COAL_ORE.defaultBlockState();
        var pick = who.pickaxe();
        who.moveTo(pos.getX() - 2, pos.getY(), pos.getZ(), 0, 0);
        pick.selfOffFrom = who.blockPosition();
        var vein = new Pickaxe.Vein(java.util.Set.of(pos), Underground.Ore.COAL, ore);
        level.players().add(player);
        try {
            level.setBlock(pos, ore, 3);
            player.moveTo(pos.getX() + 1.1, pos.getY() + 1, pos.getZ() + 0.5, 0, 0);
            pick.oreVein = vein;
            require(pick.next(level, who, null) == null, "ore supports the edge of a player's feet");
            require(!Pickaxe.harvest(level, who, pos, ore, true), "do not mine a player support");
            pick.noAvailableOre(level);
            require(pick.oreVein == null && level.getBlockState(pos).is(Blocks.COAL_ORE), "occupied ore released intact");
            player.moveTo(pos.getX() + 3, pos.getY() + 1, pos.getZ(), 0, 0);
            pick.oreVein = vein;
            require(pos.equals(pick.next(level, who, null)), "ore immediately available when player leaves");
            require(!Pickaxe.harvest(level, who, pos, Blocks.DIAMOND_ORE.defaultBlockState(), true),
                    "stale ore selection");
            var area = new net.minecraft.world.phys.AABB(pos).inflate(1.0);
            require(level.getEntitiesOfClass(ItemEntity.class, area).isEmpty(), "no drops after rejected hits");
            require(Pickaxe.harvest(level, who, pos, ore, true), "mine unoccupied coal");
            require(!Pickaxe.harvest(level, who, pos, ore, true), "do not harvest twice");
            var drops = level.getEntitiesOfClass(ItemEntity.class, area);
            require(drops.size() == 1 && drops.getFirst().getItem().is(Items.COAL)
                    && drops.getFirst().getItem().getCount() == 1, "one successful hit pays exactly one coal");
            drops.forEach(ItemEntity::discard);
        } finally {
            level.players().remove(player);
            level.setBlock(pos, original, 3);
        }
        McFriend.LOGGER.info("CI_OCCUPIED_ORE_OK");
    }

    private static void deathDrops(ServerLevel level) {
        var owner = new net.minecraft.server.level.ServerPlayer(level.getServer(), level,
                new com.mojang.authlib.GameProfile(OWNER, "Drops"),
                net.minecraft.server.level.ClientInformation.createDefault());
        var pos = level.getSharedSpawnPos().above(31);
        var drops = new ArrayList<ItemEntity>();
        try {
            for (int count : new int[]{20, 30, 3, 5}) {
                var drop = new ItemEntity(level, pos.getX(), pos.getY(), pos.getZ(),
                        new ItemStack(Items.DIAMOND, count), 0, 0, 0);
                drop.setNoGravity(true);
                if (count >= 20) FriendshipLoot.rememberDeathDrop(owner, drop);
                if (count == 3) ((FriendshipLoot.DropOrigin) drop).mcfriend$markDeathOwner(new UUID(0, 2));
                drops.add(drop);
                require(level.addFreshEntity(drop), "spawn death drop");
            }
            for (ItemEntity drop : drops) {
                if (!drop.isAlive()) continue;
                drop.tickCount = 40; // Direct tick() skips the server’s counter increment.
                drop.tick();
            }
            var merged = drops.stream().filter(ItemEntity::isAlive)
                    .filter(d -> d.getItem().getCount() == 50).findFirst()
                    .orElseThrow(() -> new IllegalStateException("same-owner drops did not merge: " + drops));
            require(OWNER.equals(((FriendshipLoot.DropOrigin) merged).mcfriend$deathOwner()), "merged owner");
            require(drops.get(2).isAlive() && drops.get(2).getItem().getCount() == 3, "foreign drops mixed");
            require(drops.get(3).isAlive() && drops.get(3).getItem().getCount() == 5, "ordinary drops mixed");
            CompoundTag tag = merged.saveWithoutId(new CompoundTag());
            for (int pass = 0; pass < 2; pass++) {
                var restored = new ItemEntity(level, 0, 0, 0, new ItemStack(Items.STONE));
                restored.load(tag);
                require(restored.getItem().getCount() == 50
                        && OWNER.equals(((FriendshipLoot.DropOrigin) restored).mcfriend$deathOwner()), "lost owner on reload");
                tag = restored.saveWithoutId(new CompoundTag());
                restored.setItem(new ItemStack(Items.STONE));
                require(((FriendshipLoot.DropOrigin) restored).mcfriend$deathOwner() == null, "replacement inherited owner");
            }
            System.out.println("CI_DEATH_DROP_ORIGIN_OK");
        } finally {
            drops.forEach(ItemEntity::discard);
        }
    }

    private static void playerHits(ServerLevel level) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var player = new net.minecraft.server.level.ServerPlayer(level.getServer(), level,
                new com.mojang.authlib.GameProfile(OWNER, "Sparring"),
                net.minecraft.server.level.ClientInformation.createDefault());
        var pos = level.getSharedSpawnPos().above(10);
        who.moveTo(pos.getX(), pos.getY(), pos.getZ(), 0, 0);
        player.moveTo(pos.getX() + 1, pos.getY(), pos.getZ(), 0, 0);
        var clock = (net.minecraft.world.level.storage.ServerLevelData) level.getLevelData();
        long start = level.getGameTime();
        float health = who.getHealth();
        try {
            int[] ticks = {0, 20, 40, 160, 1400};
            String[] stages = {"first", "warning", "refuse", "refuse", "first"};
            for (int i = 0; i < ticks.length; i++) {
                clock.setGameTime(start + ticks[i]);
                who.invulnerableTime = 0;
                who.bubble().fallSilent();
                require(who.hurt(level.damageSources().playerAttack(player), 1.0F), "hit rejected " + i);
                require(who.getHealth() == health, "player took companion health");
                require(who.refusesHelp(player) == (i == 2 || i == 3), "refusal stage " + i);
                require(!who.bubble().text().isEmpty(), "no hit response " + i);
                require(who.said().wait2(McFriend.id("player_hit_" + stages[i]), level.getGameTime()) > 0,
                        "wrong hit response " + i);
            }
        } finally {
            clock.setGameTime(start);
        }
        System.out.println("CI_PLAYER_HIT_RESPONSES_OK");
    }

    private static void supplies(ServerLevel level) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var player = new net.minecraft.server.level.ServerPlayer(level.getServer(), level,
                new com.mojang.authlib.GameProfile(OWNER, "Supplies"),
                net.minecraft.server.level.ClientInformation.createDefault());
        var feet = level.getSharedSpawnPos().above(24);
        player.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
        var target = feet.north();
        who.bag().clearContent();
        who.bag().setItem(22, new ItemStack(Items.TORCH, 16));
        who.bag().setItem(23, new ItemStack(Items.COAL));
        who.bag().setItem(24, new ItemStack(Items.STICK));
        require(!OwnMine.prepareTorchesFromBag(who) && OwnMine.carriedTorchCount(who) == 0,
                "hidden supplies unavailable");
        require(!OwnMine.placeTorch(who, () -> { throw new AssertionError("hidden torch placed"); })
                && who.bag().getItem(22).getCount() == 16 && who.bag().getItem(23).is(Items.COAL)
                && who.bag().getItem(24).is(Items.STICK), "hidden supplies preserved");
        who.bag().clearContent();
        who.bag().setItem(0, new ItemStack(Items.COAL));
        who.bag().setItem(1, new ItemStack(Items.BIRCH_LOG));
        require(OwnMine.prepareTorchesFromBag(who) && OwnMine.carriedTorchCount(who) == 4
                && who.bag().countItem(Items.BIRCH_PLANKS) == 2 && who.bag().countItem(Items.STICK) == 3
                && who.bag().countItem(Items.OAK_PLANKS) == 0, "birch recipe and leftovers");
        for (int slot = 0; slot < 27; slot++) who.bag().setItem(slot, new ItemStack(Items.STONE, 64));
        who.bag().setItem(0, new ItemStack(Items.COAL, 2));
        who.bag().setItem(1, new ItemStack(Items.STICK, 2));
        require(!OwnMine.prepareTorchesFromBag(who) && who.bag().getItem(0).getCount() == 2
                && who.bag().getItem(1).getCount() == 2, "full bag preserves fuel and sticks");
        who.bag().setItem(0, new ItemStack(Items.COAL));
        require(OwnMine.prepareTorchesFromBag(who) && OwnMine.carriedTorchCount(who) == 4
                && who.bag().getItem(1).getCount() == 1, "last coal frees a torch slot");
        who.bag().clearContent();
        who.bag().setItem(0, new ItemStack(Items.COAL));
        who.bag().setItem(1, new ItemStack(Items.STICK));
        who.ownMine().fetchTorches(new java.util.UUID(0, 991), level.getGameTime(),
                net.minecraft.core.BlockPos.ZERO, OwnMine.Goal.ALL);
        who.ownMine().finishTorchChest(who, level);
        require(!who.ownMine().fetchingTorches() && who.bag().getItem(0).is(Items.COAL)
                && who.bag().getItem(1).is(Items.STICK), "offline requester cancels before crafting");
        who.bag().clearContent();
        who.bag().setItem(0, new ItemStack(Items.COAL));
        who.bag().setItem(1, new ItemStack(Items.STICK));
        require(!OwnMine.placeTorch(who, () -> false) && OwnMine.carriedTorchCount(who) == 4,
                "failed placement keeps the four crafted torches");
        require(!OwnMine.placeTorch(who, () -> {
            for (int slot = 0; slot < 27; slot++) {
                if (who.bag().getItem(slot).is(Items.TORCH)) {
                    who.bag().setItem(slot, new ItemStack(Items.DIAMOND));
                    break;
                }
            }
            return false;
        }) && OwnMine.carriedTorchCount(who) == 1, "refund one reserved torch after slot replacement");
        require(OwnMine.placeTorch(who, () -> true) && OwnMine.carriedTorchCount(who) == 0,
                "successful placement consumes one torch");
        require(!OwnMine.placeTorch(who, () -> { throw new AssertionError("free placement"); }),
                "empty sack refuses placement");
        who.bag().clearContent();
        System.out.println("CI_MINE_TORCH_OK");
        for (boolean wall : List.of(false, true)) {
            var support = wall ? target.north() : target.below();
            level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
            for (boolean soul : List.of(false, true)) {
                var item = soul ? Items.SOUL_TORCH : Items.TORCH;
                var block = wall ? (soul ? Blocks.SOUL_WALL_TORCH : Blocks.WALL_TORCH)
                                 : (soul ? Blocks.SOUL_TORCH : Blocks.TORCH);
                who.bag().setItem(0, new ItemStack(item, 3));
                who.bag().setItem(0, ItemStack.EMPTY);
                require(!ShareSupplies.giveTorch(who, player, level, (pos, state) -> {
                    throw new AssertionError("placed from empty slot");
                }), "empty slot counted as a gift");
                who.bag().setItem(0, new ItemStack(item, 3));
                require(!ShareSupplies.giveTorch(who, player, level, (pos, state) -> {
                    require(who.bag().countItem(item) == 2, "torch not reserved before placement");
                    return false;
                }), "refusal counted as a gift");
                require(level.isEmptyBlock(target) && who.bag().countItem(item) == 3, "refused torch lost");
                require(!ShareSupplies.giveTorch(who, player, level, (pos, state) -> {
                    ItemStack remaining = who.bag().removeItemNoUpdate(0);
                    who.bag().setItem(1, remaining);
                    who.bag().setItem(0, new ItemStack(Items.DIAMOND));
                    return false;
                }), "replaced slot counted as a gift");
                require(who.bag().countItem(item) == 3 && who.bag().getItem(0).is(Items.DIAMOND),
                        "refund overwrote replacement or lost a torch");
                require(ShareSupplies.giveTorch(who, player, level, (pos, state) -> level.setBlock(pos, state, 3)),
                        "placement failed");
                require(level.getBlockState(target).is(block) && who.bag().countItem(item) == 2
                        && player.getInventory().countItem(item) == 0, "torch variant or count changed");
                level.removeBlock(target, false);
                who.bag().clearContent();
            }
            level.removeBlock(support, false);
        }
        who.bag().setItem(0, new ItemStack(Items.BREAD, 2));
        require(!ShareSupplies.giveFood(who, player) && who.bag().countItem(Items.BREAD) == 2,
                "food reserve lost during approach");
        System.out.println("CI_SHARE_SUPPLIES_OK");
    }

    static void bed(ServerLevel level) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var head = level.getSharedSpawnPos().above(20);
        var feet = head.west();
        level.setBlockAndUpdate(head.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(feet.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(head, Blocks.BEDROCK.defaultBlockState());
        require(!BoryaBed.setDown2(level, who, Blocks.RED_BED, head, Direction.EAST)
            && level.getBlockState(head).is(Blocks.BEDROCK) && level.isEmptyBlock(feet),
            "occupied bed site must stay untouched");
        level.removeBlock(head, false);
        require(BoryaBed.setDown2(level, who, Blocks.RED_BED, head, Direction.EAST)
            && BoryaBed.headboard(level, head) && level.getBlockState(feet).is(Blocks.RED_BED),
            "bed placement must write both halves");
        who.bed().assigned2(who, head);
        who.bed().take(who, level, head.north(3), Direction.EAST);
        require(who.bed().carry() == Blocks.RED_BED && level.isEmptyBlock(feet) && level.isEmptyBlock(head),
            "bed transfer must remove both halves");
        McFriend.LOGGER.info("CI_BED_TRANSFER_OK");
    }

    private static void householdGate(ServerLevel level) {
        var gate = level.getSharedSpawnPos().above(35);
        for (int dy = -1; dy <= 2; dy++) require(level.isEmptyBlock(gate.above(dy)), "door fixture needs air");
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var cow = java.util.Objects.requireNonNull(net.minecraft.world.entity.EntityType.COW.create(level));
        var help = new HouseholdHelp();
        var open = Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.OPEN, true);
        try {
            level.setBlock(gate, open, 2);
            who.moveTo(gate.getX() + 1.5, gate.getY(), gate.getZ() + 0.5, 0, 0);
            require(level.addFreshEntity(who), "spawn household helper");
            require(help.canClose(who, gate), "helper must not block its own gate");
            cow.moveTo(gate.getX() + 0.5, gate.getY(), gate.getZ() + 0.5, 0, 0);
            require(level.addFreshEntity(cow), "spawn gate occupant");
            require(!help.canClose(who, gate), "another mob is using the gate");
            cow.discard();
            level.setBlock(gate, open.setValue(BlockStateProperties.POWERED, true), 2);
            require(!help.canClose(who, gate), "powered gate stays open");
            level.setBlock(gate, open, 2);
            require(help.canClose(who, gate), "gate is clear again");
            help.target = gate;
            help.close(who);
            require(!level.getBlockState(gate).getValue(BlockStateProperties.OPEN), "gate closed");
            var door = Blocks.OAK_DOOR.defaultBlockState().setValue(BlockStateProperties.OPEN, true);
            level.setBlock(gate.below(), Blocks.STONE.defaultBlockState(), 2);
            level.setBlock(gate, door, 2);
            level.setBlock(gate.above(), door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
            level.setBlock(gate.above(2), Blocks.REDSTONE_BLOCK.defaultBlockState(), 2);
            require(!help.canClose(who, gate), "signal at the top of a door");
            level.setBlock(gate.above(2), Blocks.AIR.defaultBlockState(), 2);
            require(help.canClose(who, gate), "door is clear");
            help.close(who);
            require(!level.getBlockState(gate).getValue(BlockStateProperties.OPEN)
                && !level.getBlockState(gate.above()).getValue(BlockStateProperties.OPEN), "both halves closed");
            System.out.println("CI_HOUSEHOLD_GATE_OK");
        } finally {
            who.discard();
            cow.discard();
            for (int dy = 2; dy >= -1; dy--) level.setBlock(gate.above(dy), Blocks.AIR.defaultBlockState(), 2);
        }
    }

    static void furnace(ServerLevel level) {
        householdGate(level);
        net.donila.friend.check.ShearingCheck.check(level, Husbandry::shear);
        temporaryBlocks(level);
        repairLoad();
        repairHighlight(level);
        net.donila.friend.check.RepairCheck.repeatedBlast(level);
        portalOwner(level);
        climateRecipient(level);
        cancelPickaxe(level);
        occupiedOre(level);
        deathDrops(level);
        supplies(level);
        playerHits(level);
        bed(level);
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var pos = level.getSharedSpawnPos().above(15);
        level.setBlockAndUpdate(pos, Blocks.FURNACE.defaultBlockState());
        var furnace = (net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity) level.getBlockEntity(pos);
        who.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        who.bag().setItem(0, new ItemStack(Items.CHARCOAL, 12));
        furnace.setItem(0, new ItemStack(Items.POTATO));
        for (var fuel : List.of(Items.COAL, Items.CHARCOAL)) {
            furnace.setItem(1, new ItemStack(fuel, 64));
            HouseholdHelp.fuel(who, level, pos, furnace);
            require(furnace.getItem(1).is(fuel) && furnace.getItem(1).getCount() == 64
                && who.bag().getItem(0).getCount() == 12, "occupied fuel preserved");
        }
        furnace.setItem(1, new ItemStack(Items.CHARCOAL, 62));
        HouseholdHelp.fuel(who, level, pos, furnace);
        require(furnace.getItem(1).getCount() == 64 && who.bag().getItem(0).getCount() == 10,
            "only two charcoal fit");
        furnace.clearContent();
        level.removeBlock(pos, false);
        level.setBlockAndUpdate(pos, Blocks.FURNACE.defaultBlockState());
        HouseholdHelp.fuel(who, level, pos, furnace);
        require(who.bag().getItem(0).getCount() == 10, "replaced furnace rejected");
        level.removeBlock(pos, false);
        McFriend.LOGGER.info("CI_FURNACE_CONSERVATION_OK");
    }

    static CompoundTag beforeRestart(ServerLevel level) {
        CraftingOrder order = new CraftingOrder();
        order.start(OWNER, Items.BAKED_POTATO, 2);
        var bag = new SimpleContainer(2);
        bag.setItem(0, new ItemStack(Items.POTATO, 2));
        bag.setItem(1, new ItemStack(Items.LAVA_BUCKET));
        var stock = slots(order, bag);
        var step = order.plan(level, stock).step();
        require(step != null && step.ticks() == 200 && step.debits().size() == 2, "plan first furnace batch");
        require(order.commit(stock, step) && order.active(), "commit only first potato");
        require(bag.getItem(0).getCount() == 1 && bag.getItem(1).isEmpty(), "one potato and fuel consumed");
        require(stack(level, tag(level, order), "Supplies").is(Items.BUCKET), "fuel remainder");
        CompoundTag saved = new CompoundTag();
        order.save(saved, level.registryAccess());
        saved.put("Bag", bag.createTag(level.registryAccess()));
        death(level, saved);
        return saved;
    }

    static void death(ServerLevel level, CompoundTag saved) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var pos = level.getSharedSpawnPos().above(20);
        who.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        who.tasks().craftingOrder().load(saved, level.registryAccess());
        // The entity can tick on world startup before its customer has joined the server.
        var before = tag(level, who.tasks().craftingOrder());
        who.tasks().queue.tick(who);
        require(who.tasks().craftingOrder().active() && !who.tasks().queue.busy(who)
                && before.equals(tag(level, who.tasks().craftingOrder())),
                "loading offline changed the saved batch or blocked the shared queue");
        who.bag().setItem(0, new ItemStack(Items.POTATO));
        require(level.addFreshEntity(who), "spawn order holder");
        who.die(level.damageSources().generic());
        require(who.perished() && who.tasks().craftingOrder().occupied(), "faint retains order");
        who.kill();
        var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            who.getBoundingBox().inflate(3));
        for (var item : List.of(Items.POTATO, Items.BAKED_POTATO, Items.BUCKET)) {
            require(drops.stream().map(e -> e.getItem()).filter(stack -> stack.is(item))
                .mapToInt(ItemStack::getCount).sum() == 1, "wrong final drop count for " + item);
        }
        require(!who.tasks().craftingOrder().occupied(), "death drains order");
        McFriend.LOGGER.info("CI_ORDER_DEATH_OK");
    }

    static List<CraftingOrder.Slot> slots(CraftingOrder order, SimpleContainer... containers) {
        var slots = new ArrayList<CraftingOrder.Slot>();
        order.addSupplies(slots);
        for (SimpleContainer container : containers) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                slots.add(new CraftingOrder.Slot(container, i, null));
            }
        }
        return slots;
    }

    static CompoundTag tag(ServerLevel level, CraftingOrder order) {
        CompoundTag saved = new CompoundTag();
        order.save(saved, level.registryAccess());
        return saved.getCompound("CraftingOrder");
    }

    static ItemStack stack(ServerLevel level, CompoundTag tag, String key) {
        return ItemStack.parse(level.registryAccess(), tag.getList(key, Tag.TAG_COMPOUND).getCompound(0))
            .orElseThrow();
    }

    static void require(boolean condition, String reason) {
        if (!condition) throw new IllegalStateException(reason);
    }
}
