package net.donila.friend.task;
import net.donila.friend.platform.Platform;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

public final class MakesThings extends StationWork implements Crafts {
    @Override ServerLevel world(BoryaEntity who) { return MinePort.server(who); }
    @Override void askMaterial(BoryaEntity who, ServerLevel level, long now, boolean iron) {
        requestSmelting(who, new HouseholdAccess.Area(level), now, iron);
    }

    @Override public ItemStack master() { return atTable() ? workshop.master() : ItemStack.EMPTY; }

    @Override Step decision2(BoryaEntity who, ServerLevel world) {
        return plan(who, new HouseholdAccess.Area(world));
    }

    @Override void byChest(BoryaEntity who, ServerLevel world3, long now2) {
        chestTick(who, new HouseholdAccess.Area(world3), now2);
    }

    static final class Ready {
        final ItemStack stack;
        ItemStack taken, rest;
        Ready(ItemStack stack) { this.stack = stack; }
    }

    @Override void takeReady(BoryaEntity who, Container boxN) {
        collectTool(who, new Ready(WoodenThings.readyIn(boxN, thing2, WoodenThings.my(who, thing2), tier)));
    }

    @Override void takeTree(BoryaEntity who, Container box) { woodFromChest(who, new Visit(box)); }

    @Override void placedTree(BoryaEntity who, Container box) { returnWood(who, new Visit(box)); }

    @Override void takeStone(BoryaEntity who, Container box) { stones(who, new Visit(box)); }

    @Override void craftingTable(BoryaEntity who, ServerLevel world3, long now2) {
        placeStation(who, new HouseholdAccess.Area(world3), now2);
    }

    @Override void hintPlacement() {
        this.you.displayClientMessage(Component.translatable(placementKey(placesFurnace, "show")), true);
    }

    @Override void show(Player you, boolean on) {
        if (you instanceof ServerPlayer player && CraftingTableShow.supported(player)) {
            Platform.get().sendToPlayer(player, new CraftingTableShow(on, this.placesFurnace));
        }
    }

    @Override BlockPos byOneself(BoryaEntity who, ServerLevel world, HomeMemory.Home home) {
        return inside(who, new HouseholdAccess.Area(world), home).pos;
    }
    @Override BlockPos onPrepStreet(BoryaEntity who, ServerLevel world, HomeMemory.Home home) {
        return outside(who, new HouseholdAccess.Area(world), home).pos;
    }

    static double tableDistance(BoryaEntity who, BlockPos pos) { return pos.distToCenterSqr(who.position()); }
    static double outdoorDistance(BoryaEntity who, BlockPos pos) { return pos.distToCenterSqr(who.position()); }
    static boolean openSky(ServerLevel world, BlockPos pos) { return world.canSeeSky(pos); }
    static BlockPos position(int x, int y, int z) { return new BlockPos(x, y, z); }
    static ServerPlayer serverPlayer(Player player) { return player instanceof ServerPlayer ? (ServerPlayer)player : null; }

    static final class Indication {
        final Player player;
        final ServerLevel world;
        final BlockHitResult hit;

        Indication(Player player, ServerLevel world, BlockHitResult hit) {
            this.player = player;
            this.world = world;
            this.hit = hit;
        }

        Iterable<BoryaEntity> around(double range) { return world.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(range)); }
        BlockPos cell() {
            BlockPos pos = hit.getBlockPos();
            return world.getBlockState(pos).canBeReplaced() ? pos : pos.relative(hit.getDirection());
        }
        void message(String key) { player.displayClientMessage(Component.translatable(key), true); }
    }

    public static InteractionResult click(Player player, Level level, InteractionHand hand, BlockHitResult whereTo) {
        if (level.isClientSide() || !(level instanceof ServerLevel) || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        return indicate(new Indication(player, (ServerLevel)level, whereTo)) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override void smelter2(BoryaEntity who, ServerLevel world) {
        runSmelter(who, new HouseholdAccess.Area(world));
    }
    @Override void returnName(BoryaEntity who, ServerLevel world, long now) {
        askRepayment(who, new HouseholdAccess.Area(world), now);
    }
    @Override void underBack(BoryaEntity who, ServerLevel world, long now) {
        brokenFurnace(who, new HouseholdAccess.Area(world), now);
    }
    @Override void streetFurnace(BoryaEntity who, ServerLevel world, long now) {
        fetchFurnace(who, new HouseholdAccess.Area(world), now);
    }

    @Override void takeIron(BoryaEntity who, Container box) { ironFromChest(who, new Visit(box)); }

    @Override void takeFuel(BoryaEntity who, Container box) { fuelFromChest(who, new Visit(box)); }

    @Override void makes(BoryaEntity who, ServerLevel world) {
        workAtTable(who, new HouseholdAccess.Area(world));
    }

    @Override void trip(BoryaEntity who, ServerLevel world) {
        requestTimber(who, new HouseholdAccess.Area(world));
    }

    @Override void asked3(BoryaEntity who, ServerLevel world, long now) {
        requestResource(who, new HouseholdAccess.Area(world), now, false);
    }

    @Override void askedStone(BoryaEntity who, ServerLevel world, long now) {
        requestResource(who, new HouseholdAccess.Area(world), now, true);
    }

    @Override void street(BoryaEntity who, ServerLevel world, long now) {
        fetchTable(who, new HouseholdAccess.Area(world), now);
    }

    @Override boolean alongWillReach(BoryaEntity who, ServerLevel world3, BlockPos whereTo, double nearest) {
        return approach(who, new Target(whereTo), nearest);
    }
}
