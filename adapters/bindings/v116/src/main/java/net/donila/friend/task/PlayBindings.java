package net.donila.friend.task;

import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.glow.TrackPayload;
import net.donila.friend.move.Terrain;
import net.donila.friend.platform.Platform;
import net.donila.friend.skills.BoryaSkills;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.tag.FluidTags;
import net.minecraft.tag.ItemTags;
import net.minecraft.text.LiteralText;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.RaycastContext;

public abstract class PlayBindings {
    static UUID id(Object value) { return value instanceof UUID ? (UUID)value : ErrandWorld.id((Entity)value); }

    static class Body {
        final LivingEntity body;
        Body(Object value) { body = (LivingEntity)value; }

        boolean swung() { return body.handSwinging && body.handSwingTicks == 1; }
        boolean validPlayer() {
            if (!(body instanceof ServerPlayerEntity)) return body instanceof BoryaEntity;
            ServerPlayerEntity p = (ServerPlayerEntity)body;
            return p.getServerWorld().getServer().getPlayerManager().getPlayer(p.getUuid()) == p;
        }
        void message(String text) {
            if (body instanceof ServerPlayerEntity) ((ServerPlayerEntity)body).sendMessage(new LiteralText(text), false);
        }
        void tracking(boolean pause) {
            if (body instanceof ServerPlayerEntity) Platform.get().sendToPlayer((ServerPlayerEntity)body,
                new TrackPayload(pause ? TrackPayload.HIDE : TrackPayload.SHOW));
        }
        boolean sees(Body other) { return body.canSee(other.body); }
        double alignment(Body other) {
            return body.getRotationVec(1.0F).dotProduct(ErrandWorld.eyes(other.body).subtract(ErrandWorld.eyes(body)).normalize());
        }
        void throwSnow(BoryaEntity who, Body other) { FishingTable.snow(HouseholdAccess.world(who), who, other.body); }
        void evade(BoryaEntity who, Body other, boolean hide) {
            ServerWorld world = HouseholdAccess.world(who);
            BlockPos start = ErrandWorld.block(who);
            BlockPos pos = Spots.near(world, Spots.of(world), start, 4, hide ? 12 : 7, 2, 1, start, ErrandWorld.height(who),
                point -> hide ? world.raycast(new RaycastContext(ErrandWorld.eyes(other.body),
                    ErrandWorld.center(point).add(0, 0.9, 0), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, other.body)).getType() == HitResult.Type.BLOCK
                    : ErrandWorld.distanceSquared(ErrandWorld.block(other.body), point)
                        > ErrandWorld.distanceSquared(ErrandWorld.block(other.body), start) + 10);
            if (pos == null && hide) pos = Spots.near(world, Spots.of(world), start, 5, 9, 1, 1, start, ErrandWorld.height(who));
            if (pos != null) ErrandWorld.send(who, pos);
        }
    }

    static class Area {
        final ServerWorld world;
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
            if (player.body.getEntityWorld() != world) return Double.MAX_VALUE;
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
            if (((ServerPlayerEntity)host.body).inventory.contains(new ItemStack(Items.SNOWBALL))) return true;
            for (BlockPos p : BlockPos.iterate(center.add(-4,-2,-4), center.add(4,2,4))) {
                if (world.isChunkLoaded(p) && (world.getBlockState(p).isOf(Blocks.SNOW) || world.getBlockState(p).isOf(Blocks.SNOW_BLOCK))) return true;
            }
            return false;
        }
        boolean notes() {
            int n = 0;
            for (BlockPos p : BlockPos.iterate(center.add(-4,-2,-4), center.add(4,2,4))) {
                if (!world.isChunkLoaded(p)) continue;
                if (world.getBlockState(p).isOf(Blocks.NOTE_BLOCK)) {
                    chimes[n++] = p.toImmutable();
                    if (n == 3) return true;
                }
            }
            return false;
        }
        int aim(Body p) {
            Vec3d from = ErrandWorld.eyes(p.body);
            net.minecraft.util.hit.BlockHitResult hit = world.raycast(new RaycastContext(from,
                from.add(p.body.getRotationVec(1.0F).multiply(5)), RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, p.body));
            if (hit.getType() != HitResult.Type.BLOCK) return -1;
            for (int i = 0; i < chimes.length; i++) {
                if (hit.getBlockPos().equals(chimes[i])) return i;
            }
            return -1;
        }
        void chime(int index) {
            BlockPos p = chimes[index];
            if (!world.isChunkLoaded(p)) return;
            HouseholdAccess.look(cat, p);
            HouseholdAccess.swing(cat);
            world.spawnParticles(ParticleTypes.NOTE, p.getX() + .5, p.getY() + 1.2, p.getZ() + .5, 0, index / 4.0, 0, 0, 1.0);
            world.playSound(null, p, net.minecraft.sound.SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                net.minecraft.sound.SoundCategory.PLAYERS, .45F, .7F + index * .35F);
        }
    }

    static int prizeSlot(BoryaEntity who) {
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            ItemStack item = HouseholdAccess.stack(who, i);
            if (!item.hasCustomName() && item.getItem().isIn(ItemTags.FLOWERS) && item.getCount() > 0) return i;
        }
        return -1;
    }

    static void handOver(BoryaEntity who, int slot, Body player) {
        ItemStack gift = HouseholdAccess.stack(who, slot).split(1);
        ServerPlayerEntity target = (ServerPlayerEntity)player.body;
        if (!target.inventory.insertStack(gift)) target.dropItem(gift, false);
    }

    static boolean cook(BoryaEntity who) {
        ServerWorld world = HouseholdAccess.world(who);
        BlockPos center = ErrandWorld.block(who);
        if (!who.byHome()) return false;
        for (BlockPos p : BlockPos.iterate(center.add(-2,-1,-2), center.add(2,1,2))) {
            if (!world.isChunkLoaded(p)) continue;
            AbstractFurnaceBlockEntity stove = Furnace.there(world, p);
            if (stove == null || stove.writeNbt(new net.minecraft.nbt.NbtCompound()).contains("Lock")
                    || !stove.getStack(0).isEmpty() || !stove.getStack(2).isEmpty() || Furnace.fire(world, stove) < 200) continue;
            for (int i = 0; i < HouseholdAccess.size(who); i++) {
                ItemStack raw = HouseholdAccess.stack(who, i);
                if (raw.getItem() != Items.COD && raw.getItem() != Items.SALMON) continue;
                stove.setStack(0, raw.split(Math.min(8, Furnace.fire(world, stove) / 200)));
                stove.markDirty();
                HouseholdAccess.changed(who);
                HouseholdAccess.swing(who);
                return true;
            }
        }
        return false;
    }

    static ItemStack rod(BoryaEntity who) {
        if (who.getMainHandStack().getItem() == Items.FISHING_ROD) return who.getMainHandStack();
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
        if (stack.getItem() == Items.FISHING_ROD && stack.hasEnchantments()) return "enchanted_rod";
        return Registry.ITEM.getId(stack.getItem()).getPath();
    }

    static class Water extends FishingGround<BlockPos> {
        final ServerWorld world;
        Water(BoryaEntity who) { super(who, ErrandWorld.block(who)); world = HouseholdAccess.world(who); }
        boolean loaded(BlockPos p) { return world.isChunkLoaded(p); }
        boolean source(BlockPos p) { return world.getFluidState(p).isIn(FluidTags.WATER) && world.getFluidState(p).isStill(); }
        boolean air(BlockPos p) { return world.getBlockState(p).isAir(); }
        String dimension() { return world.getRegistryKey().getValue().toString(); }
        BlockPos pos(int x, int y, int z) { return new BlockPos(x,y,z); }
        BlockPos offset(BlockPos p, int x, int y, int z) { return p.add(x,y,z); }
        double range(BlockPos p) { return Math.sqrt(ErrandWorld.distanceSquared(ErrandWorld.block(cat), p)); }
        boolean safeBank() { return Terrain.standable(world, bank, ErrandWorld.height(cat)) && world.getFluidState(bank).isEmpty(); }
        BlockPos search(int radius, Predicate<BlockPos> fit) {
            return Spots.near(world, Spots.of(world), center, 0, radius, 2, 2, ErrandWorld.block(cat), ErrandWorld.height(cat), fit);
        }
        boolean rain() { return world.hasRain(pool.up()); }
        int lure(ItemStack rod) { return FishingTable.lure(world, rod, cat); }
        void bubbles(BoryaEntity who, boolean hit) {
            world.spawnParticles(hit ? ParticleTypes.SPLASH : ParticleTypes.FISHING,
                pool.getX()+.5, pool.getY()+1.0, pool.getZ()+.5, hit ? 6 : 1, .1, .05, .1, .01);
        }

        int catchLoot(BoryaEntity who, Angling progress) {
            ItemStack rod = rod(who);
            int best = -1;
            for (ItemStack result : FishingTable.roll(world, who, rod, pool, openWater(pool))) {
                if (result.isEmpty()) continue;
                String item = itemId(result);
                int points = PastimeRules.points(item);
                ItemStack left = ((BoryaSack)who.bag()).addStack(result);
                if (!left.isEmpty()) Toss.underFeet(who, left, who.getPos());
                progress.catchItem(points, "cod".equals(item) ? 0 : "salmon".equals(item) ? 1 :
                    "pufferfish".equals(item) ? 2 : "tropical_fish".equals(item) ? 3 : -1);
                best = Math.max(best, points);
            }
            if (rod.damage(1, world.random, null)) rod.decrement(1);
            HouseholdAccess.changed(who);
            return best;
        }
    }
}
