package net.donila.friend.task;
import java.util.List;
import java.util.UUID;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.AABB;

public final class IronStock extends FurnaceLedger<ServerLevel, BlockPos, Item, ItemEntity, ServerPlayer, AbstractFurnaceBlockEntity, ItemStack> {
    public IronStock() { super(Items.AIR, Items.IRON_INGOT, Items.RAW_IRON); }

    @Override long time(ServerLevel world) { return world.getGameTime(); }
    @Override IronThings.Spread count(BoryaEntity who, ServerLevel world) { return IronThings.countUp(who, world); }
    @Override BlockPos immutable(BlockPos pos) { return pos.immutable(); }
    @Override long pack(BlockPos pos) { return pos.asLong(); }
    @Override BlockPos position(long packed) { return BlockPos.of(packed); }
    @Override String describe(BlockPos pos) { return pos.toShortString(); }
    @Override String itemKey(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }
    @Override UUID user(ServerLevel world, BlockPos pos) {
        ServerPlayer player = Furnace.whoFurnace(world, pos);
        return player == null ? null : player.getUUID();
    }
    @Override UUID giver(BoryaEntity.PickedUp pickup) { return pickup.offFrom().getUUID(); }
    @Override boolean matchesDebt(BoryaEntity who, BoryaEntity.PickedUp pickup) { return approachDebt(who, pickup.what()); }

    @Override boolean noFurnace(BoryaEntity who, ServerLevel world) {
        return smelter2() == null && Furnace.choice(who, world, ProductionSite.centerOf(who.home().home())) == null;
    }
    @Override boolean loaded(ServerLevel world, BlockPos pos) { return world.isLoaded(pos); }
    @Override AbstractFurnaceBlockEntity station(ServerLevel world, BlockPos pos) { return Furnace.there(world, pos); }
    @Override boolean locked(ServerLevel world, AbstractFurnaceBlockEntity furnace) {
        return !net.donila.friend.box.Box.unlocked(world, furnace);
    }
    @Override int ore(AbstractFurnaceBlockEntity furnace) { return Furnace.ore(furnace); }
    @Override int ingots(AbstractFurnaceBlockEntity furnace) { return Furnace.ingot(furnace); }
    @Override int fuelCount(AbstractFurnaceBlockEntity furnace) { return furnace.getItem(1).getCount(); }
    @Override Item fuelType(AbstractFurnaceBlockEntity furnace) { return furnace.getItem(1).getItem(); }
    @Override int burnTime(ServerLevel world, AbstractFurnaceBlockEntity furnace) { return Furnace.burns(world, furnace); }
    @Override int fullDuration(ServerLevel world3, AbstractFurnaceBlockEntity furnace2) {
        return AbstractFurnaceBlockEntity.getFuel().getOrDefault(this.wasFuel2, 0);
    }

    Player debt2(ServerLevel world3) {
        return this.debtWho == null ? null : world3.getPlayerByUUID(this.debtWho);
    }

    ResourceLocation phraseReturn() {
        return switch (this.debtWhat) {
            case INGOT -> Lines.FURNACE_RETURN_INGOT;
            case ORE -> Lines.FURNACE_RETURN_ORE;
            case FUEL -> Lines.FURNACE_RETURN_FUEL;
        };
    }

    @Override boolean iron(ItemStack s) { return IronThings.iron(s); }
    @Override boolean depositFuel(BoryaEntity who, ItemStack s) {
        return s.is(debtThing) || AbstractFurnaceBlockEntity.isFuel(s);
    }

    Player brokeWho(ServerLevel world3) {
        return this.brokeWho == null ? null : world3.getPlayerByUUID(this.brokeWho);
    }

    @Override UUID breaker(ServerLevel world) { return Furnace.whoBroke(world, smelter2); }
    @Override boolean breakerAlive(ServerLevel world) {
        Player player = brokeWho(world);
        return player != null && player.isAlive();
    }
    @Override List<ItemEntity> drops(ServerLevel world, double radius) {
        return world.getEntitiesOfClass(ItemEntity.class, new AABB(broke).inflate(radius), Entity::isAlive);
    }
    @Override boolean ironDrop(ItemEntity drop) { return IronThings.iron(drop.getItem()); }
    @Override boolean furnaceDrop(ItemEntity drop) { return drop.getItem().getItem() == Items.FURNACE; }
    @Override boolean fuelDrop(ItemEntity drop) { return drop.getItem().getItem() == wasFuel2; }
    @Override int amount(ItemEntity drop) { return drop.getItem().getCount(); }
    @Override int collect(BoryaEntity who, ItemEntity drop, int amount) {
        ItemStack stack = drop.getItem();
        ItemStack taken = stack.split(amount);
        ItemStack remainder = who.stow(taken.copy());
        if (!remainder.isEmpty()) stack.grow(remainder.getCount());
        if (stack.isEmpty()) drop.discard();
        else drop.setItem(stack);
        return amount - remainder.getCount();
    }
    @Override boolean mayReplace(ServerLevel world, BoryaEntity who, BlockPos pos) {
        return WoodenThings.maySetDown(world, who, pos);
    }
    @Override BlockPos replacement(ServerLevel world, BoryaEntity who, BlockPos pos) {
        return WoodenThings.whereSetDown(world, who, pos);
    }
    @Override boolean place(ServerLevel world, BoryaEntity who, BlockPos pos) {
        return Furnace.setDown2(who, world, pos);
    }
    @Override int recoverDebt(ServerPlayer player) { return Furnace.tookFrom(player, debtWhat, debtThing, debt); }
    @Override void removeIngots(ServerLevel world, int amount) { Furnace.byTakeMy(world, smelter2, amount); }
    @Override void returnIngots(BoryaEntity who, int amount) {
        ItemStack remainder = who.stow(new ItemStack(Items.IRON_INGOT, amount));
        if (!remainder.isEmpty()) {
            who.spawnAtLocation(remainder);
        }
    }
    @Override void complain(BoryaEntity who, ServerPlayer player, long until) {
        player.displayClientMessage(Component.translatable("mcfriend.furnace.jerk"), false);
        who.pouts(player, until);
    }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) update(who, (ServerLevel) who.level(), who.tickCount);
    }

    public void saved(CompoundTag t) { write(new CompanionTag(t)); }
    public void readIt(CompoundTag t) { read(new CompanionTag(t)); }

    @Override Item itemByKey(String name) {
        ResourceLocation id = name.isEmpty() ? null : ResourceLocation.tryParse(name);
        return id == null ? Items.AIR : (Item)BuiltInRegistries.ITEM.get(id);
    }

    public enum What {
        INGOT,
        ORE,
        FUEL;
    }
}
