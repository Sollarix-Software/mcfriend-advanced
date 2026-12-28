package net.donila.friend.task;
import net.donila.friend.platform.Platform;
import net.minecraft.text.TranslatableText;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;

import net.donila.friend.task.CraftingTableShow;
import net.donila.friend.task.WoodenThings;

import net.donila.friend.task.Crafts;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.donila.friend.net.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class MakesThings extends StationWork implements Crafts {
    @Override ServerWorld world(BoryaEntity who) { return MinePort.server(who); }
    @Override void askMaterial(BoryaEntity who, ServerWorld level, long now, boolean iron) {
        requestSmelting(who, new HouseholdAccess.Area(level), now, iron);
    }

    @Override public ItemStack master() { return atTable() ? workshop.master() : ItemStack.EMPTY; }

    @Override Step decision2(BoryaEntity who, ServerWorld world) {
        return plan(who, new HouseholdAccess.Area(world));
    }

    @Override void byChest(BoryaEntity who, ServerWorld world3, long now2) {
        chestTick(who, new HouseholdAccess.Area(world3), now2);
    }

    static final class Ready {
        final ItemStack stack;
        ItemStack taken, rest;
        Ready(ItemStack stack) { this.stack = stack; }
    }

    @Override void takeReady(BoryaEntity who, Inventory boxN) {
        collectTool(who, new Ready(WoodenThings.readyIn(boxN, thing2, WoodenThings.my(who, thing2), tier)));
    }

    @Override void takeTree(BoryaEntity who, Inventory box) { woodFromChest(who, new Visit(box)); }

    @Override void placedTree(BoryaEntity who, Inventory box) { returnWood(who, new Visit(box)); }

    @Override void takeStone(BoryaEntity who, Inventory box) { stones(who, new Visit(box)); }

    @Override void craftingTable(BoryaEntity who, ServerWorld world3, long now2) {
        placeStation(who, new HouseholdAccess.Area(world3), now2);
    }

    @Override void hintPlacement() {
        this.you.sendMessage((Text)new TranslatableText((String)(placementKey(placesFurnace, "show"))), true);
    }

    @Override void show(PlayerEntity you, boolean on) {
        ServerPlayerEntity player;
        if (you instanceof ServerPlayerEntity && Platform.get().canSend((ServerPlayerEntity)(player = (ServerPlayerEntity)you), CraftingTableShow.TYPE)) {
            Platform.get().sendToPlayer((ServerPlayerEntity)player, (CustomPayload)new CraftingTableShow(on, this.placesFurnace));
        }
    }

    @Override BlockPos byOneself(BoryaEntity who, ServerWorld world, HomeMemory.Home home) {
        return inside(who, new HouseholdAccess.Area(world), home).pos;
    }
    @Override BlockPos onPrepStreet(BoryaEntity who, ServerWorld world, HomeMemory.Home home) {
        return outside(who, new HouseholdAccess.Area(world), home).pos;
    }

    static double tableDistance(BoryaEntity who, BlockPos pos) { return Vec3d.ofCenter(pos).squaredDistanceTo(who.getPos()); }
    static double outdoorDistance(BoryaEntity who, BlockPos pos) { return pos.getSquaredDistance(who.getBlockPos()); }
    static boolean openSky(ServerWorld world, BlockPos pos) { return world.isSkyVisible(pos); }
    static BlockPos position(int x, int y, int z) { return new BlockPos(x, y, z); }
    static ServerPlayerEntity serverPlayer(PlayerEntity player) { return player instanceof ServerPlayerEntity ? (ServerPlayerEntity)player : null; }

    static final class Indication {
        final PlayerEntity player;
        final ServerWorld world;
        final BlockHitResult hit;

        Indication(PlayerEntity player, ServerWorld world, BlockHitResult hit) {
            this.player = player;
            this.world = world;
            this.hit = hit;
        }

        Iterable<BoryaEntity> around(double range) { return world.getNonSpectatingEntities(BoryaEntity.class, player.getBoundingBox().expand(range)); }
        BlockPos cell() {
            BlockPos pos = hit.getBlockPos();
            return world.getBlockState(pos).getMaterial().isReplaceable() ? pos : pos.offset(hit.getSide());
        }
        void message(String key) { player.sendMessage(new TranslatableText(key), true); }
    }

    public static ActionResult click(PlayerEntity player, World level, Hand hand, BlockHitResult whereTo) {
        if (level.isClient() || !(level instanceof ServerWorld) || hand != Hand.MAIN_HAND) return ActionResult.PASS;
        return indicate(new Indication(player, (ServerWorld)level, whereTo)) ? ActionResult.SUCCESS : ActionResult.PASS;
    }

    @Override void smelter2(BoryaEntity who, ServerWorld world) {
        runSmelter(who, new HouseholdAccess.Area(world));
    }
    @Override void returnName(BoryaEntity who, ServerWorld world, long now) {
        askRepayment(who, new HouseholdAccess.Area(world), now);
    }
    @Override void underBack(BoryaEntity who, ServerWorld world, long now) {
        brokenFurnace(who, new HouseholdAccess.Area(world), now);
    }
    @Override void streetFurnace(BoryaEntity who, ServerWorld world, long now) {
        fetchFurnace(who, new HouseholdAccess.Area(world), now);
    }

    @Override void takeIron(BoryaEntity who, Inventory box) { ironFromChest(who, new Visit(box)); }

    @Override void takeFuel(BoryaEntity who, Inventory box) { fuelFromChest(who, new Visit(box)); }

    @Override void makes(BoryaEntity who, ServerWorld world) {
        workAtTable(who, new HouseholdAccess.Area(world));
    }

    @Override void trip(BoryaEntity who, ServerWorld world) {
        requestTimber(who, new HouseholdAccess.Area(world));
    }

    @Override void asked3(BoryaEntity who, ServerWorld world, long now) {
        requestResource(who, new HouseholdAccess.Area(world), now, false);
    }

    @Override void askedStone(BoryaEntity who, ServerWorld world, long now) {
        requestResource(who, new HouseholdAccess.Area(world), now, true);
    }

    @Override void street(BoryaEntity who, ServerWorld world, long now) {
        fetchTable(who, new HouseholdAccess.Area(world), now);
    }

    @Override boolean alongWillReach(BoryaEntity who, ServerWorld world3, BlockPos whereTo, double nearest) {
        return approach(who, new Target(whereTo), nearest);
    }
}
