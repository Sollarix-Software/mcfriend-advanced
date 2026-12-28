package net.donila.friend.task;

import net.donila.friend.shim.ItemOwner;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wood.Axes;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class Inventory extends BagRequests<ServerWorld, BlockPos, ItemStack, ItemEntity> {
    long time(ServerWorld world) { return world.getTime(); }
    BlockPos other(ServerWorld world, BlockPos pos) { return net.donila.friend.box.HomeStorage.other(world, pos); }
    BlockPos storage(BoryaEntity who, ServerWorld world, double far, Predicate<BlockPos> allowed) {
        return Excess.chest(who, world, far, allowed);
    }
    boolean gift(ItemEntity item) { return ItemOwner.of(item) instanceof PlayerEntity; }
    boolean needed(BoryaEntity who, ItemEntity item) { return Excess.needDoes(who, item); }
    boolean food(ItemEntity item) { return Eat.mayFromHand(item.getStack()); }
    boolean returnTool(BoryaEntity who, ItemEntity item) {
        ItemStack offered = item.getStack();
        return Tools.genus(offered) != null && !(Tools.waitAxe(who) && Axes.fit(offered));
    }
    void pickUp(BoryaEntity who, ItemEntity item) { who.pull(item); }
    Inventory.Request request(ItemEntity item, long now, double radius, boolean follow) {
        return new Inventory.Request(item, now, radius, follow);
    }
    ItemStack toss(BoryaEntity who) { return Excess.tossed(who); }
    boolean empty(ItemStack stack) { return stack.isEmpty(); }
    String description(ItemStack stack) { return stack.getName().getString(); }
    int count(ItemStack stack) { return stack.getCount(); }

    public static PlayerEntity you(BoryaEntity who) {
        return who.nearbyOwner(10.0);
    }

    public void picksUp(BoryaEntity who, Box box, Predicate<ItemEntity> take) {
        if (!(who.getEntityWorld() instanceof ServerWorld) || !(who.bag() instanceof SimpleInventory)) return;
        ServerWorld world = (ServerWorld)who.getEntityWorld();
        if (!needsSpace(who, world)) return;
        SimpleInventory sack = (SimpleInventory)who.bag();
        cannotFit(who, world, world.getEntitiesByClass(ItemEntity.class, box,
                item -> item.isAlive() && take.test(item) && !sack.canInsert(item.getStack())));
    }

    public NbtCompound save() {
        NbtCompound t = new NbtCompound();
        t.putBoolean("Предупредил", this.warned);
        t.putLong("ВыкинулФраза", this.tossedPhraseIn);
        t.putLong("НеДошёлДо", this.notSteppedToTo);
        return t;
    }

    public void load(NbtCompound t) {
        this.warned = t.getBoolean("Предупредил");
        this.tossedPhraseIn = t.contains("ВыкинулФраза") ? t.getLong("ВыкинулФраза") : -4611686018427387904L;
        this.notSteppedToTo = t.contains("НеДошёлДо") ? t.getLong("НеДошёлДо") : -4611686018427387904L;
    }

    public record Request(ItemEntity thing2, long whenName, double far, boolean button) {
    }
}

