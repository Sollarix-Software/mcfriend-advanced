package net.donila.friend.task;
import net.donila.friend.platform.FurnaceData;

import java.util.UUID;

import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.Vec3;

public final class Furnace extends FurnaceWork {
    private static final FurnaceSearch.Breaks<BlockPos> BROKE = new FurnaceSearch.Breaks<>();

    private Furnace() {
    }

    static AbstractFurnaceBlockEntity there(ServerLevel world3, BlockPos p) {
        if (p != null && world3.getBlockState(p).is(Blocks.FURNACE)) {
            return world3.getBlockEntity(p) instanceof AbstractFurnaceBlockEntity furnace2 ? furnace2 : null;
        } else {
            return null;
        }
    }

    // A locked furnace still exists for ownership tracking, but cannot be used or removed.
    static AbstractFurnaceBlockEntity accessible(ServerLevel world, BlockPos pos) {
        if (pos == null || !world.hasChunkAt(pos)) return null;
        AbstractFurnaceBlockEntity furnace = there(world, pos);
        return Box.unlocked(world, furnace) ? furnace : null;
    }

    static int ore(AbstractFurnaceBlockEntity furnace2) { return new Load(furnace2).oreCount(); }
    static int ingot(AbstractFurnaceBlockEntity furnace2) { return new Load(furnace2).ingotCount(); }

    static int burns(ServerLevel world3, AbstractFurnaceBlockEntity furnace2) {
        return FurnaceData.burnTime(world3, furnace2);
    }

    static int fire(ServerLevel world3, AbstractFurnaceBlockEntity furnace2) {
        ItemStack s = furnace2.getItem(1);
        return burns(world3, furnace2) + s.getCount() * AbstractFurnaceBlockEntity.getFuel().getOrDefault(s.getItem(), 0);
    }

    static boolean free(ServerLevel world3, BlockPos p) {
        AbstractFurnaceBlockEntity furnace = accessible(world3, p);
        return isolated(furnace == null ? null : new Load(furnace), Direction.values(),
            d -> world3.getBlockState(p.relative(d)).is(Blocks.HOPPER));
    }

    static BlockPos freeNearby(ServerLevel world3, BlockPos where, BlockPos except) {
        return new FurnaceSearch<BlockPos, LevelChunk, LevelChunkSection>() {
            LevelChunk chunk(int x, int z) { return world3.getChunkSource().getChunkNow(x, z); }
            int sections(LevelChunk chunk) { return chunk.getSections().length; }
            LevelChunkSection section(LevelChunk chunk, int index) { return chunk.getSections()[index]; }
            int lower(LevelChunk piece3, int index) { return (piece3.getMinSection() + index) * 16; }
            boolean possible(LevelChunkSection part) { return !part.hasOnlyAir() && part.maybeHas(s -> s.is(Blocks.FURNACE)); }
            boolean furnace(LevelChunkSection part, int x, int y, int z) { return part.getBlockState(x, y, z).is(Blocks.FURNACE); }
            BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
            boolean free(BlockPos pos) { return Furnace.free(world3, pos); }
        }.nearby(where.getX(), where.getY(), where.getZ(), except);
    }

    static BlockPos choice(BoryaEntity who, ServerLevel world3, BlockPos byHome) {
        IronStock ledger = who.stockIron();
        if (ledger.smelter2() != null && accessible(world3, ledger.smelter2()) == null) return null;
        return choose(ledger.smelter2(), ledger.furnace(), pos -> world3.isLoaded(pos),
            pos -> there(world3, pos) != null, pos -> free(world3, pos),
            () -> ledger.furnace(null, false), () -> freeNearby(world3, byHome, null));
    }

    static boolean inSack(BoryaEntity who) {
        return Box.has(who.bag(), s -> s.is(Items.FURNACE));
    }

    static boolean withDoes(BoryaEntity who, ServerLevel world3) { return craft(who); }
    static boolean setDown2(BoryaEntity who, ServerLevel world3, BlockPos where) { return place(who, new Site(world3, where)); }
    static boolean tookAway(BoryaEntity who, ServerLevel world3, BlockPos where) { return retrieve(who, new Site(world3, where)); }

    static final class Reservation {
        ItemStack stack;
        Reservation(ItemStack stack) { this.stack = stack; }
        void drop(BoryaEntity who) {
            who.spawnAtLocation(stack);
        }
    }

    static final class Site {
        final ServerLevel world;
        final BlockPos pos;
        Site(ServerLevel world, BlockPos pos) { this.world = world; this.pos = pos; }
        boolean empty() {
            AbstractFurnaceBlockEntity furnace = accessible(world, pos);
            return furnace != null && furnace.isEmpty();
        }
        boolean remove(BoryaEntity who) { return world.destroyBlock(pos, false, who); }
        boolean install(BoryaEntity who) {
            Direction toward = Direction.getNearest(who.getX() - (pos.getX() + 0.5), 0.0, who.getZ() - (pos.getZ() + 0.5));
            BlockState s = (BlockState)Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, toward.getAxis().isHorizontal() ? toward : Direction.NORTH);
            if (!world.setBlock(pos, s, 3)) return false;
            world.playSound(null, pos, s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
            world.gameEvent(GameEvent.BLOCK_PLACE, pos, Context.of(who, s));
            who.swing(InteractionHand.MAIN_HAND);
            return true;
        }
    }

    static int placedOre(BoryaEntity who, AbstractFurnaceBlockEntity furnace2, int howMany) {
        return WorkshopMaterials.ore(who, new Load(furnace2), howMany);
    }

    static final class Load extends Contents<ItemStack, Container, Item> {
        final AbstractFurnaceBlockEntity furnace;
        Load(AbstractFurnaceBlockEntity furnace) { super(Excess.ACCESS, furnace); this.furnace = furnace; }
        Item item(ItemStack stack) { return stack.getItem(); }
        ItemStack sample(Item item) { return new ItemStack(item); }
        ItemStack take(BoryaEntity who, ItemStack sample, int amount) { return Toss.take(who.bag(), sample, amount); }
        ItemStack stow(BoryaEntity who, ItemStack stack, int amount) { return who.stow(stack.split(amount)); }
        boolean ingot(ItemStack stack) { return IronThings.ingot(stack); }
        boolean ore(ItemStack stack) { return IronThings.raw(stack); }
    }

    static boolean heatIt(BoryaEntity who, ServerLevel world, AbstractFurnaceBlockEntity furnace2, int ore) {
        return WorkshopMaterials.heat(who, new HouseholdAccess.Area(world), new Load(furnace2), ore);
    }

    static int takeIngot(BoryaEntity who, AbstractFurnaceBlockEntity furnace2, int howMany) {
        return new Load(furnace2).collect(who, howMany);
    }

    static void byTakeMy(ServerLevel world3, BlockPos where, int howMany) {
        new Load(there(world3, where)).subtract(howMany);
    }

    static ServerPlayer whoFurnace(ServerLevel world3, BlockPos p) {
        Vec3 center = Vec3.atCenterOf(p);
        return FurnaceSearch.user(world3.players(), player -> !player.isSpectator() && player.isAlive(),
            player -> player.distanceToSqr(center), player -> player.containerMenu instanceof AbstractFurnaceMenu);
    }

    static int tookFrom(ServerPlayer player, IronStock.What what, Item thing2, int howMany) {
        Container inventory = player.getInventory();
        int taken = FurnaceSearch.recover(howMany, player.containerMenu.getCarried(), inventory.getContainerSize(), inventory::getItem,
            stack -> approach2(stack, what, thing2),
            stack -> what != IronStock.What.FUEL && !stack.isEmpty() && IronThings.iron(stack),
            ItemStack::getCount, ItemStack::shrink);
        inventory.setChanged();
        player.containerMenu.broadcastChanges();
        player.inventoryMenu.broadcastChanges();
        return taken;
    }

    private static boolean approach2(ItemStack s, IronStock.What what, Item thing2) {
        return matchesDebt(what, s.isEmpty(), IronThings.ingot(s), IronThings.raw(s), s.getItem() == thing2);
    }

    public static void broke2(Level level, Player player, BlockPos where, BlockState what) {
        if (level instanceof ServerLevel && what.is(Blocks.FURNACE)) {
            BROKE.record(where.immutable(), ErrandWorld.id(player), level.getGameTime());
        }
    }

    static UUID whoBroke(ServerLevel world3, BlockPos where) {
        return BROKE.take(where, world3.getGameTime());
    }
}
