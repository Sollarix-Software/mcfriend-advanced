package net.donila.friend.task;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.glow.TrackPayload;
import net.donila.friend.move.Terrain;
import net.donila.friend.platform.GameCompat;
import net.donila.friend.platform.Platform;
import net.donila.friend.skills.BoryaSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public abstract class PlayBindings {
    static UUID id(Object value) { return value instanceof UUID ? (UUID)value : ErrandWorld.id((Entity)value); }

    static class Body {
        final LivingEntity body;
        Body(Object value) { body = (LivingEntity)value; }

        boolean swung() { return body.swinging && body.swingTime == 1; }
        boolean validPlayer() {
            if (!(body instanceof ServerPlayer)) return body instanceof BoryaEntity;
            ServerPlayer p = (ServerPlayer)body;
            return p.serverLevel().getServer().getPlayerList().getPlayer(p.getUUID()) == p;
        }
        void message(String text) {
            if (body instanceof ServerPlayer player) player.displayClientMessage(Component.literal(text), false);
        }
        void tracking(boolean pause) {
            if (body instanceof ServerPlayer) Platform.get().sendToPlayer((ServerPlayer)body,
                new TrackPayload(pause ? TrackPayload.HIDE : TrackPayload.SHOW));
        }
        boolean sees(Body other) { return body.hasLineOfSight(other.body); }
        double alignment(Body other) {
            return body.getLookAngle().dot(ErrandWorld.eyes(other.body).subtract(ErrandWorld.eyes(body)).normalize());
        }
        void throwSnow(BoryaEntity who, Body other) { snow(HouseholdAccess.world(who), who, other.body); }
        void evade(BoryaEntity who, Body other, boolean hide) {
            ServerLevel world = HouseholdAccess.world(who);
            BlockPos start = ErrandWorld.block(who);
            BlockPos pos = Spots.near(world, Spots.of(world), start, 4, hide ? 12 : 7, 2, 1, start, ErrandWorld.height(who),
                point -> hide ? world.clip(GameCompat.blockRay(ErrandWorld.eyes(other.body),
                    ErrandWorld.center(point).add(0, 0.9, 0))).getType() == HitResult.Type.BLOCK
                    : ErrandWorld.distanceSquared(ErrandWorld.block(other.body), point)
                        > ErrandWorld.distanceSquared(ErrandWorld.block(other.body), start) + 10);
            if (pos == null && hide) pos = Spots.near(world, Spots.of(world), start, 5, 9, 1, 1, start, ErrandWorld.height(who));
            if (pos != null) ErrandWorld.send(who, pos);
        }
    }

    static class Area {
        final ServerLevel world;
        final BoryaEntity cat;
        final BlockPos center;
        BlockPos prize;
        final BlockPos[] chimes = new BlockPos[3];

        Area(BoryaEntity who) {
            world = HouseholdAccess.world(who);
            cat = who;
            center = ErrandWorld.block(who);
        }
        double range(Body player, boolean hunt) {
            if (player.body.level() != world) return Double.MAX_VALUE;
            return ErrandWorld.center(hunt ? prize : center).distanceTo(ErrandWorld.position(player.body));
        }
        void explore(BoryaEntity who) {
            BlockPos point = Spots.near(world, Spots.of(world), center, 5, 14, 2, 1, ErrandWorld.block(who), ErrandWorld.height(who));
            if (point != null) ErrandWorld.send(who, point);
        }
        boolean choosePlace() {
            int radius = 4 + IdleWorld.random(cat).nextInt(8);
            prize = Spots.near(world, Spots.of(world), center, radius, radius + 3, 2, 1, center, ErrandWorld.height(cat));
            return prize != null;
        }
        boolean snow(Body host) {
            if (((ServerPlayer)host.body).getInventory().contains(new ItemStack(Items.SNOWBALL))) return true;
            for (BlockPos p : BlockPos.betweenClosed(center.offset(-4,-2,-4), center.offset(4,2,4))) {
                if (world.isLoaded(p) && (world.getBlockState(p).is(Blocks.SNOW) || world.getBlockState(p).is(Blocks.SNOW_BLOCK))) return true;
            }
            return false;
        }
        boolean notes() {
            int n = 0;
            for (BlockPos p : BlockPos.betweenClosed(center.offset(-4,-2,-4), center.offset(4,2,4))) {
                if (!world.isLoaded(p)) continue;
                if (world.getBlockState(p).is(Blocks.NOTE_BLOCK) || world.getBlockState(p).is(Blocks.AMETHYST_BLOCK)) {
                    chimes[n++] = p.immutable();
                    if (n == 3) return true;
                }
            }
            return false;
        }
        int aim(Body p) {
            Vec3 from = ErrandWorld.eyes(p.body);
            var hit = world.clip(GameCompat.blockRay(from, from.add(p.body.getLookAngle().scale(5))));
            if (hit.getType() != HitResult.Type.BLOCK) return -1;
            for (int i = 0; i < chimes.length; i++) {
                if (hit.getBlockPos().equals(chimes[i])) return i;
            }
            return -1;
        }
        void chime(int index) {
            BlockPos p = chimes[index];
            if (!world.isLoaded(p)) return;
            HouseholdAccess.look(cat, p);
            HouseholdAccess.swing(cat);
            world.sendParticles(ParticleTypes.NOTE, p.getX() + .5, p.getY() + 1.2, p.getZ() + .5, 0, index / 4.0, 0, 0, 1.0);
            world.playSound(null, p, net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,
                net.minecraft.sounds.SoundSource.PLAYERS, .45F, .7F + index * .35F);
        }
    }

    static int prizeSlot(BoryaEntity who) {
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            ItemStack item = HouseholdAccess.stack(who, i);
            if (!item.isEmpty() && !FishingTable.named(item) && item.getItem() instanceof net.minecraft.world.item.BlockItem flower
                    && flower.getBlock().defaultBlockState().is(net.minecraft.tags.BlockTags.FLOWERS)) return i;
        }
        return -1;
    }

    static void handOver(BoryaEntity who, int slot, Body player) {
        ItemStack gift = HouseholdAccess.stack(who, slot).split(1);
        ServerPlayer target = (ServerPlayer)player.body;
        if (!target.getInventory().add(gift)) target.drop(gift, false);
    }

    static boolean cook(BoryaEntity who) {
        ServerLevel world = HouseholdAccess.world(who);
        BlockPos center = ErrandWorld.block(who);
        if (!who.byHome()) return false;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-2,-1,-2), center.offset(2,1,2))) {
            if (!world.isLoaded(p)) continue;
            AbstractFurnaceBlockEntity stove = Furnace.accessible(world, p);
            if (stove == null || !stove.getItem(0).isEmpty() || !stove.getItem(2).isEmpty() || Furnace.fire(world, stove) < 200) continue;
            for (int i = 0; i < HouseholdAccess.size(who); i++) {
                ItemStack raw = HouseholdAccess.stack(who, i);
                if (raw.getItem() != Items.COD && raw.getItem() != Items.SALMON) continue;
                stove.setItem(0, raw.split(Math.min(8, Furnace.fire(world, stove) / 200)));
                stove.setChanged();
                HouseholdAccess.changed(who);
                HouseholdAccess.swing(who);
                return true;
            }
        }
        return false;
    }

    static ItemStack rod(BoryaEntity who) {
        if (who.getMainHandItem().getItem() == Items.FISHING_ROD) return who.getMainHandItem();
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            ItemStack item = HouseholdAccess.stack(who, i);
            if (item.getItem() == Items.FISHING_ROD) return item;
        }
        return ItemStack.EMPTY;
    }

    static boolean space(BoryaEntity who) {
        for (int i = 0; i < BoryaSkills.bagSlots(); i++) if (HouseholdAccess.stack(who, i).isEmpty()) return true;
        return false;
    }

    public static String itemId(ItemStack stack) {
        if (stack.getItem() == Items.FISHING_ROD && stack.isEnchanted()) return "enchanted_rod";
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    static List<ItemStack> roll(ServerLevel world, BoryaEntity cat, ItemStack rod, BlockPos pool, boolean open) {
        // Vanilla's treasure entry requires a hook in open water. The detached hook never owns a player.
        FishingHook hook = new FishingHook(EntityType.FISHING_BOBBER, world);
        hook.setPos(pool.getX() + .5, pool.getY() + 1.0, pool.getZ() + .5);
        LootParams context = new LootParams.Builder(world)
            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pool))
            .withParameter(LootContextParams.TOOL, rod)
            .withParameter(LootContextParams.THIS_ENTITY, open ? hook : cat)
            .withLuck(FishingTable.luck(world, rod, cat))
            .create(LootContextParamSets.FISHING);
        return FishingTable.loot(world, context);
    }

    static void snow(ServerLevel world, BoryaEntity cat, LivingEntity target) {
        Snowball snowball = new Snowball(EntityType.SNOWBALL, world);
        snowball.setOwner(cat);
        snowball.setPos(cat.getX(), cat.getEyeY() - .1, cat.getZ());
        double rise = target.getY() + target.getBbHeight() * .55 - snowball.getY() + cat.distanceToSqr(target) * .008;
        snowball.shoot(target.getX() - cat.getX(), rise, target.getZ() - cat.getZ(), 1.4F, 3F);
        world.addFreshEntity(snowball);
    }

    static class Water extends FishingGround<BlockPos> {
        final ServerLevel world;
        Water(BoryaEntity who) { super(who, ErrandWorld.block(who)); world = HouseholdAccess.world(who); }
        boolean loaded(BlockPos p) { return world.isLoaded(p); }
        boolean source(BlockPos p) { return world.getFluidState(p).is(FluidTags.WATER) && world.getFluidState(p).isSource(); }
        boolean air(BlockPos p) { return world.getBlockState(p).isAir(); }
        String dimension() { return world.dimension().location().toString(); }
        BlockPos pos(int x, int y, int z) { return new BlockPos(x,y,z); }
        BlockPos offset(BlockPos p, int x, int y, int z) { return p.offset(x,y,z); }
        double range(BlockPos p) { return Math.sqrt(ErrandWorld.distanceSquared(ErrandWorld.block(cat), p)); }
        boolean safeBank() { return Terrain.standable(world, bank, ErrandWorld.height(cat)) && world.getFluidState(bank).isEmpty(); }
        BlockPos search(int radius, Predicate<BlockPos> fit) {
            return Spots.near(world, Spots.of(world), center, 0, radius, 2, 2, ErrandWorld.block(cat), ErrandWorld.height(cat), fit);
        }
        boolean rain() { return world.isRainingAt(pool.above()); }
        int lure(ItemStack rod) { return FishingTable.lure(world, rod, cat); }
        void bubbles(BoryaEntity who, boolean hit) {
            world.sendParticles(hit ? ParticleTypes.SPLASH : ParticleTypes.FISHING,
                pool.getX()+.5, pool.getY()+1.0, pool.getZ()+.5, hit ? 6 : 1, .1, .05, .1, .01);
        }

        int catchLoot(BoryaEntity who, Angling progress) {
            ItemStack rod = rod(who);
            int best = -1;
            for (ItemStack result : roll(world, who, rod, pool, openWater(pool))) {
                if (result.isEmpty()) continue;
                String item = itemId(result);
                int points = PastimeRules.points(item);
                ItemStack left = ((BoryaSack)who.bag()).addItem(result);
                if (!left.isEmpty()) Toss.underFeet(who, left, who.position());
                progress.catchItem(points, "cod".equals(item) ? 0 : "salmon".equals(item) ? 1 :
                    "pufferfish".equals(item) ? 2 : "tropical_fish".equals(item) ? 3 : -1);
                best = Math.max(best, points);
            }
            GameCompat.wearMainHand(rod, who);
            HouseholdAccess.changed(who);
            return best;
        }
    }
}
