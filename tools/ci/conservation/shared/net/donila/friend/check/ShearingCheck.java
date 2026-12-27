package net.donila.friend.check;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ShearingCheck {
    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-000000000167");

    private ShearingCheck() {}

    public interface Cut {
        void shear(ServerLevel level, BoryaEntity who, Sheep sheep);
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new IllegalStateException(message);
    }

    public static void check(ServerLevel level, Cut cut) {
        var who = ModEntities.BORYA.create(level);
        // Forge reobfuscates inherited calls through the mapped vanilla owner.
        net.minecraft.world.entity.Entity actor = who;
        actor.moveTo(6, 180, 5, 0, 0);
        who.bag().clearContent();
        var diamonds = new net.minecraft.world.entity.item.ItemEntity(level, 6, 180, 5, new ItemStack(Items.DIAMOND, 5));
        diamonds.setTarget(OWNER);
        diamonds.setPickUpDelay(100);
        var wool = new net.minecraft.world.entity.item.ItemEntity(level, 6, 180, 5, new ItemStack(Items.WHITE_WOOL, 7));
        require(level.addFreshEntity(diamonds) && level.addFreshEntity(wool), "old sheep drops");
        var first = net.minecraft.world.entity.EntityType.SHEEP.create(level);
        var second = net.minecraft.world.entity.EntityType.SHEEP.create(level);
        first.moveTo(6, 180, 5, 0, 0);
        second.moveTo(6, 180, 5, 0, 0);
        first.setColor(net.minecraft.world.item.DyeColor.WHITE);
        second.setColor(net.minecraft.world.item.DyeColor.WHITE);
        cut.shear(level, who, first);
        int collected = 0;
        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            ItemStack stack = who.bag().getItem(i);
            if (stack.getItem() == Items.WHITE_WOOL) collected += stack.getCount();
            require(stack.getItem() != Items.DIAMOND, "foreign diamond in bag");
        }
        require(first.isSheared() && !second.isSheared() && collected >= 1 && collected <= 3, "first sheep");
        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++)
            who.bag().setItem(i, new ItemStack(Items.DIRT, 64));
        cut.shear(level, who, second);
        int ground = 0;
        for (var item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, actor.getBoundingBox().inflate(4),
                e -> e.isAlive() && e != wool && e.getItem().getItem() == Items.WHITE_WOOL)) {
            ground += item.getItem().getCount();
            item.discard();
        }
        require(second.isSheared() && ground >= 1 && ground <= 3, "second sheep with full bag");
        require(wool.isAlive() && wool.getItem().getCount() == 7, "old wool");
        var data = new CompoundTag();
        diamonds.saveWithoutId(data);
        require(diamonds.isAlive() && diamonds.getItem().getCount() == 5 && data.getShort("PickupDelay") == 100
                && OWNER.equals(data.getUUID("Owner")), "reserved diamonds");
        diamonds.discard();
        wool.discard();
        System.out.println("CI_SHEARING_OK diamonds=5 oldWool=7 bag=" + collected + " ground=" + ground);
    }
}
