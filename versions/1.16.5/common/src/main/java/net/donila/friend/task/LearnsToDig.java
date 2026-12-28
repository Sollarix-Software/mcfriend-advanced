/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.donila.friend.platform.Platform;
import net.donila.friend.shim.Stacks;
import net.minecraft.text.TranslatableText;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.MineWindow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Pickaxe;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.donila.friend.net.CustomPayload;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class LearnsToDig extends MiningLesson<PlayerEntity, Vec3d> {
    static final int RANK = 12;
    public static volatile int effect;

    @Override boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    @Override PlayerEntity student(BoryaEntity who) { return Pickaxe.you(MinePort.server(who), who, 28.0); }
    @Override void look(BoryaEntity who) { who.eyes().look2(hand, false); }
    @Override void open() { sentOffWindow(you); }
    @Override boolean supportsWindow() {
        return you instanceof ServerPlayerEntity && Platform.get().canSend((ServerPlayerEntity)you, MineWindow.TYPE);
    }

    static final LessonPick<ItemStack> PICK = new LessonPick<ItemStack>() {
        ItemStack main(BoryaEntity who) { return who.getMainHandStack(); }
        ItemStack none() { return ItemStack.EMPTY; }
        boolean empty(ItemStack stack) { return stack.isEmpty(); }
        boolean owner(ItemStack stack) { return FormerOwnerPickaxe.she(stack); }
        boolean pick(ItemStack stack) { return stack.getItem() instanceof PickaxeItem; }
        int slots(BoryaEntity who) { return who.bag().size(); }
        ItemStack item(BoryaEntity who, int i) { return who.bag().getStack(i); }
        String name(ItemStack stack) { return stack.getName().getString(); }
        void stash(BoryaEntity who,ItemStack stack) {
            if (who.bag() instanceof SimpleInventory) {
                ItemStack remainder = ((SimpleInventory)who.bag()).addStack(stack.copy());
                who.setStackInHand(Hand.MAIN_HAND, remainder.isEmpty() ? ItemStack.EMPTY : remainder);
            }
        }
        void display(BoryaEntity who,ItemStack stack) {
            who.equipStack(EquipmentSlot.OFFHAND, Stacks.copyWithCount(stack, 1));
            who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.0F);
        }
    };

    @Override void equip(BoryaEntity who) {
        PICK.equip(who);
        hand = whereHand(who);
        look(who);
    }

    static ItemStack foundPickaxe(BoryaEntity who) {
        return PICK.foundPickaxe(who);
    }

    static Vec3d whereHand(BoryaEntity who) {
        float corner2 = who.bodyYaw * ((float)Math.PI / 180);
        double AHEAD = 0.55;
        double LEFT = 0.3;
        return new Vec3d(who.getX() - (double)MathHelper.sin((float)corner2) * AHEAD + (double)MathHelper.cos((float)corner2) * LEFT, who.getY() + (double)who.getHeight() * 0.58, who.getZ() + (double)MathHelper.cos((float)corner2) * AHEAD + (double)MathHelper.sin((float)corner2) * LEFT);
    }

    @Override void celebrate(BoryaEntity who) {
        World world = who.getEntityWorld();
        if (world instanceof ServerWorld) {
            ServerWorld world3 = (ServerWorld)world;
            world3.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
        }
        who.showLevelN();
        if (this.you != null) {
            this.you.sendMessage((Text)new TranslatableText((String)"mcfriend.mine.level", (Object[])new Object[]{MineProgress.levelN()}), true);
            this.you.playSound(SoundEvents.BLOCK_GLASS_STEP, SoundCategory.PLAYERS, 1.0f, 1.0f);
            this.you.playSound((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BELL, SoundCategory.PLAYERS, 0.8f, 1.0f);
            this.you.sendMessage((Text)new TranslatableText((String)"mcfriend.mine.learned").formatted(Formatting.GREEN), false);
        }
    }

    static void sentOffWindow(PlayerEntity you) {
        ServerPlayerEntity player;
        if (you instanceof ServerPlayerEntity && Platform.get().canSend((ServerPlayerEntity)(player = (ServerPlayerEntity)you), MineWindow.TYPE)) {
            Platform.get().sendToPlayer((ServerPlayerEntity)player, (CustomPayload)new MineWindow());
            McFriend.LOGGER.info("Боря: учёба кирке — окно шахты у тебя");
        }
    }

    @Override void putAway(BoryaEntity who) {
        who.toolFor(Blocks.COAL_ORE.getDefaultState());
        Gaze.release2(who, this.hand);
    }
}
