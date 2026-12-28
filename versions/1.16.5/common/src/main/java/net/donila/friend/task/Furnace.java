/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.minecraft.nbt.NbtCompound;

import java.util.UUID;

import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.IronThings;
import net.donila.friend.task.IronStock;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.AbstractFurnaceScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public final class Furnace extends FurnaceWork {
    private static final FurnaceSearch.Breaks<BlockPos> BROKE = new FurnaceSearch.Breaks<>();

    private Furnace() {
    }

    static AbstractFurnaceBlockEntity there(ServerWorld world3, BlockPos p) {
        AbstractFurnaceBlockEntity furnace2;
        if (p == null || !world3.getBlockState(p).isOf(Blocks.FURNACE)) {
            return null;
        }
        BlockEntity be = world3.getBlockEntity(p);
        return be instanceof AbstractFurnaceBlockEntity ? (furnace2 = (AbstractFurnaceBlockEntity)be) : null;
    }

    static int ore(AbstractFurnaceBlockEntity furnace2) { return new Load(furnace2).oreCount(); }
    static int ingot(AbstractFurnaceBlockEntity furnace2) { return new Load(furnace2).ingotCount(); }

    static int burns(ServerWorld world3, AbstractFurnaceBlockEntity furnace2) {
        return furnace2.writeNbt(new NbtCompound()).getShort("BurnTime");
    }

    static int fire(ServerWorld world3, AbstractFurnaceBlockEntity furnace2) {
        ItemStack s = furnace2.getStack(1);
        return Furnace.burns(world3, furnace2) + s.getCount() * AbstractFurnaceBlockEntity.createFuelTimeMap().getOrDefault(s.getItem(), 0);
    }

    static boolean free(ServerWorld world3, BlockPos p) {
        AbstractFurnaceBlockEntity furnace = there(world3, p);
        return isolated(furnace == null ? null : new Load(furnace), Direction.values(),
            d -> world3.getBlockState(p.offset(d)).isOf(Blocks.HOPPER));
    }

    static BlockPos freeNearby(ServerWorld world3, BlockPos where, BlockPos except) {
        return new FurnaceSearch<BlockPos, WorldChunk, ChunkSection>() {
            WorldChunk chunk(int x, int z) { return world3.getChunkManager().getWorldChunk(x, z); }
            int sections(WorldChunk chunk) { return chunk.getSectionArray().length; }
            ChunkSection section(WorldChunk chunk, int index) { return chunk.getSectionArray()[index]; }
            int lower(WorldChunk piece3, int index) { return index * 16; }
            boolean possible(ChunkSection part) { return !part.isEmpty() && part.hasAny(s -> s.isOf(Blocks.FURNACE)); }
            boolean furnace(ChunkSection part, int x, int y, int z) { return part.getBlockState(x, y, z).isOf(Blocks.FURNACE); }
            BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
            boolean free(BlockPos pos) { return Furnace.free(world3, pos); }
        }.nearby(where.getX(), where.getY(), where.getZ(), except);
    }

    static BlockPos choice(BoryaEntity who, ServerWorld world3, BlockPos byHome) {
        IronStock ledger = who.stockIron();
        return choose(ledger.smelter2(), ledger.furnace(), pos -> world3.canSetBlock(pos),
            pos -> there(world3, pos) != null, pos -> free(world3, pos),
            () -> ledger.furnace(null, false), () -> freeNearby(world3, byHome, null));
    }

    static boolean inSack(BoryaEntity who) {
        return Box.has(who.bag(), s -> s.getItem() == Items.FURNACE);
    }

    static boolean withDoes(BoryaEntity who, ServerWorld world3) { return craft(who); }
    static boolean setDown2(BoryaEntity who, ServerWorld world3, BlockPos where) { return place(who, new Site(world3, where)); }
    static boolean tookAway(BoryaEntity who, ServerWorld world3, BlockPos where) { return retrieve(who, new Site(world3, where)); }

    static final class Reservation {
        ItemStack stack;
        Reservation(ItemStack stack) { this.stack = stack; }
        void drop(BoryaEntity who) {
            who.dropStack(stack);
        }
    }

    static final class Site {
        final ServerWorld world;
        final BlockPos pos;
        Site(ServerWorld world, BlockPos pos) { this.world = world; this.pos = pos; }
        boolean empty() {
            AbstractFurnaceBlockEntity furnace = there(world, pos);
            return furnace != null && furnace.isEmpty();
        }
        boolean remove(BoryaEntity who) { return world.breakBlock(pos, false, who); }
        boolean install(BoryaEntity who) {
            Direction toward = Direction.getFacing((double)(who.getX() - ((double)pos.getX() + 0.5)), (double)0.0, (double)(who.getZ() - ((double)pos.getZ() + 0.5)));
            BlockState s = (BlockState)Blocks.FURNACE.getDefaultState().with((Property)AbstractFurnaceBlock.FACING, (Comparable)(toward.getAxis().isHorizontal() ? toward : Direction.NORTH));
            if (!world.setBlockState(pos, s, 3)) return false;
            world.playSound(null, pos, s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 0.8f);
            who.swingHand(Hand.MAIN_HAND);
            return true;
        }
    }

    static int placedOre(BoryaEntity who, AbstractFurnaceBlockEntity furnace2, int howMany) {
        return WorkshopMaterials.ore(who, new Load(furnace2), howMany);
    }

    static final class Load extends Contents<ItemStack, Inventory, Item> {
        final AbstractFurnaceBlockEntity furnace;
        Load(AbstractFurnaceBlockEntity furnace) { super(Excess.ACCESS, furnace); this.furnace = furnace; }
        Item item(ItemStack stack) { return stack.getItem(); }
        ItemStack sample(Item item) { return new ItemStack(item); }
        ItemStack take(BoryaEntity who, ItemStack sample, int amount) { return Toss.take(who.bag(), sample, amount); }
        ItemStack stow(BoryaEntity who, ItemStack stack, int amount) { return who.stow(stack.split(amount)); }
        boolean ingot(ItemStack stack) { return IronThings.ingot(stack); }
        boolean ore(ItemStack stack) { return IronThings.raw(stack); }
    }

    static boolean heatIt(BoryaEntity who, ServerWorld world, AbstractFurnaceBlockEntity furnace2, int ore) {
        return WorkshopMaterials.heat(who, new HouseholdAccess.Area(world), new Load(furnace2), ore);
    }

    static int takeIngot(BoryaEntity who, AbstractFurnaceBlockEntity furnace2, int howMany) {
        return new Load(furnace2).collect(who, howMany);
    }

    static void byTakeMy(ServerWorld world3, BlockPos where, int howMany) {
        new Load(there(world3, where)).subtract(howMany);
    }

    static ServerPlayerEntity whoFurnace(ServerWorld world3, BlockPos p) {
        Vec3d center = Vec3d.ofCenter((Vec3i)p);
        return FurnaceSearch.user(world3.getPlayers(), player -> !player.isSpectator() && player.isAlive(),
            player -> player.squaredDistanceTo(center), player -> player.currentScreenHandler instanceof AbstractFurnaceScreenHandler);
    }

    static int tookFrom(ServerPlayerEntity player, IronStock.What what, Item thing2, int howMany) {
        Inventory inventory = player.inventory;
        int taken = FurnaceSearch.recover(howMany, player.inventory.getCursorStack(), inventory.size(), inventory::getStack,
            stack -> approach2(stack, what, thing2),
            stack -> what != IronStock.What.FUEL && !stack.isEmpty() && IronThings.iron(stack),
            ItemStack::getCount, ItemStack::decrement);
        inventory.markDirty();
        player.currentScreenHandler.sendContentUpdates();
        player.playerScreenHandler.sendContentUpdates();
        return taken;
    }

    private static boolean approach2(ItemStack s, IronStock.What what, Item thing2) {
        return matchesDebt(what, s.isEmpty(), IronThings.ingot(s), IronThings.raw(s), s.getItem() == thing2);
    }

    public static void broke2(World level, PlayerEntity player, BlockPos where, BlockState what) {
        if (level instanceof ServerWorld && what.isOf(Blocks.FURNACE)) {
            BROKE.record(where.toImmutable(), ErrandWorld.id(player), level.getTime());
        }
    }

    static UUID whoBroke(ServerWorld world3, BlockPos where) {
        return BROKE.take(where, world3.getTime());
    }
}
