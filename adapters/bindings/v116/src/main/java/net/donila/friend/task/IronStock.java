package net.donila.friend.task;
import net.donila.friend.platform.PositionText;
import net.minecraft.text.TranslatableText;
import java.util.List;
import java.util.UUID;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class IronStock extends FurnaceLedger<ServerWorld, BlockPos, Item, ItemEntity, ServerPlayerEntity, AbstractFurnaceBlockEntity, ItemStack> {
    public IronStock() { super(Items.AIR, Items.IRON_INGOT, Items.IRON_ORE); }

    @Override long time(ServerWorld world) { return world.getTime(); }
    @Override IronThings.Spread count(BoryaEntity who, ServerWorld world) { return IronThings.countUp(who, world); }
    @Override BlockPos immutable(BlockPos pos) { return pos.toImmutable(); }
    @Override long pack(BlockPos pos) { return pos.asLong(); }
    @Override BlockPos position(long packed) { return BlockPos.fromLong(packed); }
    @Override String describe(BlockPos pos) { return PositionText.format(pos); }
    @Override String itemKey(Item item) { return Registry.ITEM.getId(item).toString(); }
    @Override UUID user(ServerWorld world, BlockPos pos) {
        ServerPlayerEntity player = Furnace.whoFurnace(world, pos);
        return player == null ? null : player.getUuid();
    }
    @Override UUID giver(BoryaEntity.PickedUp pickup) { return pickup.offFrom().getUuid(); }
    @Override boolean matchesDebt(BoryaEntity who, BoryaEntity.PickedUp pickup) { return approachDebt(who, pickup.what()); }

    @Override boolean noFurnace(BoryaEntity who, ServerWorld world) {
        return Furnace.choice(who, world, ProductionSite.centerOf(who.home().home())) == null;
    }
    @Override boolean loaded(ServerWorld world, BlockPos pos) { return world.canSetBlock(pos); }
    @Override AbstractFurnaceBlockEntity station(ServerWorld world, BlockPos pos) { return Furnace.there(world, pos); }
    @Override int ore(AbstractFurnaceBlockEntity furnace) { return Furnace.ore(furnace); }
    @Override int ingots(AbstractFurnaceBlockEntity furnace) { return Furnace.ingot(furnace); }
    @Override int fuelCount(AbstractFurnaceBlockEntity furnace) { return furnace.getStack(1).getCount(); }
    @Override Item fuelType(AbstractFurnaceBlockEntity furnace) { return furnace.getStack(1).getItem(); }
    @Override int burnTime(ServerWorld world, AbstractFurnaceBlockEntity furnace) { return Furnace.burns(world, furnace); }
    @Override int fullDuration(ServerWorld world3, AbstractFurnaceBlockEntity furnace2) {
        return AbstractFurnaceBlockEntity.createFuelTimeMap().getOrDefault(this.wasFuel2, 0);
    }

    PlayerEntity debt2(ServerWorld world3) {
        return this.debtWho == null ? null : world3.getPlayerByUuid(this.debtWho);
    }

    Identifier phraseReturn() {
        return switch (this.debtWhat.ordinal()) {
            default -> throw new IllegalStateException(null, null);
            case 0 -> Lines.FURNACE_RETURN_INGOT;
            case 1 -> Lines.FURNACE_RETURN_ORE;
            case 2 -> Lines.FURNACE_RETURN_FUEL;
        };
    }

    @Override boolean iron(ItemStack s) { return IronThings.iron(s); }
    @Override boolean depositFuel(BoryaEntity who, ItemStack s) {
        return s.getItem() == debtThing || AbstractFurnaceBlockEntity.canUseAsFuel(s);
    }

    PlayerEntity brokeWho(ServerWorld world3) {
        return this.brokeWho == null ? null : world3.getPlayerByUuid(this.brokeWho);
    }

    @Override UUID breaker(ServerWorld world) { return Furnace.whoBroke(world, smelter2); }
    @Override boolean breakerAlive(ServerWorld world) {
        PlayerEntity player = brokeWho(world);
        return player != null && player.isAlive();
    }
    @Override List<ItemEntity> drops(ServerWorld world, double radius) {
        return world.getEntitiesByClass(ItemEntity.class, new Box(broke).expand(radius), Entity::isAlive);
    }
    @Override boolean ironDrop(ItemEntity drop) { return IronThings.iron(drop.getStack()); }
    @Override boolean furnaceDrop(ItemEntity drop) { return drop.getStack().getItem() == Items.FURNACE; }
    @Override boolean fuelDrop(ItemEntity drop) { return drop.getStack().getItem() == wasFuel2; }
    @Override int amount(ItemEntity drop) { return drop.getStack().getCount(); }
    @Override int collect(BoryaEntity who, ItemEntity drop, int amount) {
        ItemStack stack = drop.getStack();
        ItemStack taken = stack.split(amount);
        ItemStack remainder = who.stow(taken.copy());
        if (!remainder.isEmpty()) stack.increment(remainder.getCount());
        if (stack.isEmpty()) drop.remove();
        else drop.setStack(stack);
        return amount - remainder.getCount();
    }
    @Override boolean mayReplace(ServerWorld world, BoryaEntity who, BlockPos pos) {
        return WoodenThings.maySetDown(world, who, pos);
    }
    @Override BlockPos replacement(ServerWorld world, BoryaEntity who, BlockPos pos) {
        return WoodenThings.whereSetDown(world, who, pos);
    }
    @Override boolean place(ServerWorld world, BoryaEntity who, BlockPos pos) {
        return Furnace.setDown2(who, world, pos);
    }
    @Override int recoverDebt(ServerPlayerEntity player) { return Furnace.tookFrom(player, debtWhat, debtThing, debt); }
    @Override void removeIngots(ServerWorld world, int amount) { Furnace.byTakeMy(world, smelter2, amount); }
    @Override void returnIngots(BoryaEntity who, int amount) {
        ItemStack remainder = who.stow(new ItemStack(Items.IRON_INGOT, amount));
        if (!remainder.isEmpty()) {
            who.dropStack(remainder);
        }
    }
    @Override void complain(BoryaEntity who, ServerPlayerEntity player, long until) {
        player.sendMessage(new TranslatableText("mcfriend.furnace.jerk"), false);
        who.pouts(player, until);
    }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) update(who, (ServerWorld) who.getEntityWorld(), who.age);
    }

    public void saved(NbtCompound t) { write(new CompanionTag(t)); }
    public void readIt(NbtCompound t) { read(new CompanionTag(t)); }

    @Override Item itemByKey(String name) {
        Identifier id = name.isEmpty() ? null : Identifier.tryParse((String)name);
        return id == null ? Items.AIR : (Item)Registry.ITEM.get(id);
    }

    public static enum What {
        INGOT,
        ORE,
        FUEL;

    }
}
