package net.donila.friend.check;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.Entity;
import net.donila.friend.entity.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A real Corpse entity, without adding the optional mod to the compile classpath. */
public final class CorpseCheck {
    private CorpseCheck() {}

    public static void verify(ServerLevel level, Player player) {
        try {
            var deathType = Class.forName("de.maxhenkel.corpse.corelib.death.Death");
            var corpseType = Class.forName("de.maxhenkel.corpse.entities.CorpseEntity");
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 7));
            Object death = deathType.getMethod("fromPlayer", Player.class).invoke(null, player);
            Object corpse = corpseType.getMethod("createFromDeath", Player.class, deathType)
                    .invoke(null, player, death);
            player.getInventory().clearContent();
            String pkg = "net.donila.friend.module.recovery.";
            var adapterType = Class.forName(pkg + "RecoveryAdapter");
            var constructor = adapterType.getDeclaredConstructor(String.class);
            constructor.setAccessible(true);
            Object adapter = constructor.newInstance("corpse");
            var identify = adapterType.getDeclaredMethod("identify", Object.class);
            identify.setAccessible(true);
            if (identify.invoke(adapter, corpse) == null) throw new AssertionError("corpse identity");
            var targetType = Class.forName(pkg + "RecoveryTarget");
            var load = targetType.getDeclaredMethod("loadAll", CompoundTag.class);
            var save = targetType.getDeclaredMethod("saveAll", CompoundTag.class, Map.class);
            load.setAccessible(true);
            save.setAccessible(true);
            var root = new CompoundTag();
            var entries = new ListTag();
            var entry = new CompoundTag();
            entry.putString("provider", "corpse");
            entry.putUUID("owner", ((Entity)player).getUUID());
            entry.putUUID("death", (UUID)deathType.getMethod("getId").invoke(death));
            entry.putUUID("entity", ((Entity)corpse).getUUID());
            entry.putString("dimension", "minecraft:overworld");
            entries.add(entry);
            root.put("targets", entries);
            Object targets = load.invoke(null, root);
            var carry = Class.forName(pkg + "CorpseTransfer").getDeclaredMethod("carryOnce",
                    adapterType, Object.class, Container.class, Map.class, boolean.class);
            carry.setAccessible(true);
            var contents = adapterType.getDeclaredMethod("contents", Object.class);
            contents.setAccessible(true);
            Container bag = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level)).bag();
            bag.clearContent();
            for (int i = 0; i < 9; i++) bag.setItem(i, new ItemStack(Items.STONE, 64));
            if ((int)carry.invoke(null, adapter, corpse, bag, targets, true) != 0 || diamonds(contents.invoke(adapter, corpse)) != 7
                    || bag.countItem(Items.DIAMOND) != 0) throw new AssertionError("full bag or hidden slots");
            targets = load.invoke(null, save.invoke(null, new CompoundTag(), targets));
            bag.setItem(0, new ItemStack(Items.DIAMOND, 62));
            if ((int)carry.invoke(null, adapter, corpse, bag, targets, false) != 0
                    || diamonds(contents.invoke(adapter, corpse)) != 7) throw new AssertionError("disabled transfer");
            if ((int)carry.invoke(null, adapter, corpse, bag, targets, true) != 2 || diamonds(contents.invoke(adapter, corpse)) != 5
                    || bag.countItem(Items.DIAMOND) != 64) throw new AssertionError("partial stack");
            targets = load.invoke(null, save.invoke(null, new CompoundTag(), targets));
            bag.setItem(1, ItemStack.EMPTY);
            if ((int)carry.invoke(null, adapter, corpse, bag, targets, true) != 0 || diamonds(contents.invoke(adapter, corpse)) != 5
                    || bag.countItem(Items.DIAMOND) != 64) throw new AssertionError("partial transfer repeated");
            System.out.println("CI_CORPSE_TRANSFER_OK full=0 disabled=0 partial=2 repeat=0 bag=64 corpse=5 total=69");
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Corpse integration", failure);
        }
    }

    private static int diamonds(Object inventories) {
        int count = 0;
        for (Object inventory : (List<?>)inventories) {
            for (Object entry : (List<?>)inventory) {
                if (entry instanceof ItemStack stack && stack.is(Items.DIAMOND)) count += stack.getCount();
            }
        }
        return count;
    }
}
