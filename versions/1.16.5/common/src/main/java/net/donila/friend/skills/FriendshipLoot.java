package net.donila.friend.skills;
import net.donila.friend.shim.ServerValues;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.platform.Platform;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/** Чужие вещи хранятся отдельно от расходников, с UUID исходного владельца. */
public final class FriendshipLoot extends LootRecovery.Guard<BlockPos> {
    public interface Origin {
        void mcfriendMark(UUID owner);
        UUID mcfriendOrigin();
    }

    private final ItemStack[] saved = { ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY };

    public static UUID origin(ItemEntity drop) {
        return drop instanceof Origin ? ((Origin) drop).mcfriendOrigin() : null;
    }

    static boolean enabled() {
        Platform p = Platform.get();
        return LootRecovery.enabled(p.isModLoaded("corpse") || p.isModLoaded("gravestone")
                || p.isModLoaded("tombstone") || p.isModLoaded("gravestones") || p.isModLoaded("simpletomb")
                || p.isModLoaded("universal_graves") || p.isModLoaded("yigd"));
    }

    public static void remember(PlayerEntity player, ItemEntity drop) {
        if (!(player instanceof net.minecraft.server.network.ServerPlayerEntity) || !(drop instanceof Origin)) return;
        try (WorldSkills.Scope scope = WorldSkills.activate((net.minecraft.server.network.ServerPlayerEntity)player)) {
            if (!enabled()) return;
        }
        UUID id = player.getUuid();
        ((Origin) drop).mcfriendMark(id);
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        LootRecovery.begin(world.getEntitiesByClass(BoryaEntity.class, player.getBoundingBox().expand(48),
                b -> b.isAlive() && !b.inFaint()), new FriendshipMind.FriendshipView(player), world.getTime(),
            who -> who.friendshipState().loot.lootOwner,
            (who, until) -> who.friendshipState().loot.beginGuard(id, player.getBlockPos(), until));
    }

    public BlockPos target(BoryaEntity who) {
        return target(FriendshipLoot::enabled, () -> who.getEntityWorld().getTime(), () -> STORE.empty(saved));
    }

    private void finish() {
        finishGuard(STORE.empty(saved));
    }

    public void guard(BoryaEntity who) {
        if (!patrol(target(who), who.age, lootOwner)) return;
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        Box area = new Box(lootDeath).expand(5);
        if (!world.getChunkManager().isChunkLoaded(lootDeath.getX() >> 4, lootDeath.getZ() >> 4)) return;
        boolean danger = LootRecovery.danger(world.getEntitiesByClass(HostileEntity.class, area, HostileEntity::isAlive).size(),
            BlockPos.iterate(lootDeath.add(-2, -1, -2), lootDeath.add(2, 1, 2)),
            pos -> world.getBlockState(pos).isOf(Blocks.CACTUS) || world.getBlockState(pos).isOf(Blocks.FIRE)
                || world.getBlockState(pos).isOf(Blocks.LAVA));
        LootRecovery.watch(who, lootOwner, () -> new FriendshipMind.FriendshipView(world.getPlayerByUuid(lootOwner)),
            world.getEntitiesByClass(ItemEntity.class, area, e -> lootOwner.equals(origin(e))), danger,
            drop -> LootRecovery.reachable(drop.isAlive(), drop.isOnGround(), drop.getStack().getCount(), who.distanceTo(drop)),
            this::rescue, drop -> LootRecovery.preserve(ServerValues.age(drop),
                age -> ((net.donila.friend.mixin.ItemAgeAccess) drop).mcfriendAge(age)), () -> {});
    }

    public boolean rescue(ItemEntity drop) {
        if (!LootRecovery.originMatches(lootOwner, origin(drop), drop.isAlive(), drop.getStack().isEmpty())) return false;
        return LootRecovery.rescue(drop.getStack(), ItemStack::getCount, this::store, drop::remove, drop::setStack);
    }

    private ItemStack store(ItemStack incoming) {
        return STORE.insert(saved, incoming);
    }

    private static final RescueStore<ItemStack[], ItemStack> STORE = new RescueStore<ItemStack[], ItemStack>() {
        int size(ItemStack[] items) { return items.length; }
        ItemStack get(ItemStack[] items, int slot) { return items[slot]; }
        void set(ItemStack[] items, int slot, ItemStack stack) { items[slot] = stack; }
        ItemStack copy(ItemStack stack) { return stack.copy(); }
        int count(ItemStack stack) { return stack.getCount(); }
        int limit(ItemStack stack) { return stack.getMaxCount(); }
        boolean compatible(ItemStack first, ItemStack second) { return BoryaSack.canMerge(first, second); }
        ItemStack split(ItemStack stack, int amount) { return stack.split(amount); }
        void increase(ItemStack stack, int amount) { stack.increment(amount); }
        void decrease(ItemStack stack, int amount) { stack.decrement(amount); }
        void changed(ItemStack[] items) {  }
        ItemStack emptyStack() { return ItemStack.EMPTY; }
    };

    public boolean returnTo(BoryaEntity who, PlayerEntity player) {
        return LootRecovery.deliver(who, new FriendshipMind.FriendshipView(player), lootOwner, new int[]{0, 1, 2}, slot ->
            STORE.giveSeparate(saved, slot, player.inventory::insertStack), this::finish);
    }

    public void release(BoryaEntity who) {
        STORE.release(saved, item -> who.dropStack(item) != null);
        finish();
    }

    public void write(NbtCompound tag) {
        if (lootOwner == null) return;
        tag.putUuid("RescueOwner", lootOwner);
        if (lootDeath != null) {
            tag.putLong("RescueAt", lootDeath.asLong());
            tag.putLong("RescueUntil", lootGuardUntil);
        }
        for (int i = 0; i < saved.length; i++)
            if (!saved[i].isEmpty()) tag.put("RescueSlot" + i, saved[i].writeNbt(new NbtCompound()));
    }

    public void read(NbtCompound tag) {
        lootOwner = tag.containsUuid("RescueOwner") ? tag.getUuid("RescueOwner") : null;
        lootDeath = lootOwner != null && tag.contains("RescueAt") ? BlockPos.fromLong(tag.getLong("RescueAt")) : null;
        lootGuardUntil = tag.getLong("RescueUntil");
        for (int i = 0; i < saved.length; i++)
            saved[i] = tag.contains("RescueSlot" + i) ? ItemStack.fromNbt(tag.getCompound("RescueSlot" + i)) : ItemStack.EMPTY;
    }
}
