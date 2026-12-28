package net.donila.friend.task;

import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wood.Axes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

public final class Inventory extends BagRequests<ServerLevel, BlockPos, ItemStack, ItemEntity> {
    long time(ServerLevel world) { return world.getGameTime(); }
    BlockPos other(ServerLevel world, BlockPos pos) { return net.donila.friend.box.HomeStorage.other(world, pos); }
    BlockPos storage(BoryaEntity who, ServerLevel world, double far, Predicate<BlockPos> allowed) {
        return Excess.chest(who, world, far, allowed);
    }
    boolean gift(ItemEntity item) { return item.getOwner() instanceof Player; }
    boolean needed(BoryaEntity who, ItemEntity item) { return Excess.needDoes(who, item); }
    boolean food(ItemEntity item) { return Eat.mayFromHand(item.getItem()); }
    boolean returnTool(BoryaEntity who, ItemEntity item) {
        ItemStack offered = item.getItem();
        return Tools.genus(offered) != null && !(Tools.waitAxe(who) && Axes.fit(offered));
    }
    void pickUp(BoryaEntity who, ItemEntity item) { who.pull(item); }
    Inventory.Request request(ItemEntity item, long now, double radius, boolean follow) {
        return new Inventory.Request(item, now, radius, follow);
    }
    ItemStack toss(BoryaEntity who) { return Excess.tossed(who); }
    boolean empty(ItemStack stack) { return stack.isEmpty(); }
    String description(ItemStack stack) { return stack.getHoverName().getString(); }
    int count(ItemStack stack) { return stack.getCount(); }

    public static Player you(BoryaEntity who) {
        return who.nearbyOwner(10.0);
    }

    public void picksUp(BoryaEntity who, AABB box, Predicate<ItemEntity> take) {
        if (who.level() instanceof ServerLevel world && who.bag() instanceof SimpleContainer sack && needsSpace(who, world)) {
            cannotFit(who, world, world.getEntitiesOfClass(ItemEntity.class, box,
                    item -> item.isAlive() && take.test(item) && !sack.canAddItem(item.getItem())));
        }
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putBoolean("Предупредил", this.warned);
        t.putLong("ВыкинулФраза", this.tossedPhraseIn);
        t.putLong("НеДошёлДо", this.notSteppedToTo);
        return t;
    }

    public void load(CompoundTag t) {
        this.warned = t.getBoolean("Предупредил");
        this.tossedPhraseIn = t.contains("ВыкинулФраза") ? t.getLong("ВыкинулФраза") : -4611686018427387904L;
        this.notSteppedToTo = t.contains("НеДошёлДо") ? t.getLong("НеДошёлДо") : -4611686018427387904L;
    }

    public record Request(ItemEntity thing2, long whenName, double far, boolean button) {
    }
}
