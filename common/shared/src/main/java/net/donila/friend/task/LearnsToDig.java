package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.MineWindow;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class LearnsToDig extends MiningLesson<Player, Vec3> {
    static final int RANK = 12;
    public static volatile int effect;

    @Override boolean grounded(BoryaEntity who) { return who.onGround(); }
    @Override Player student(BoryaEntity who) { return Pickaxe.you(MinePort.server(who), who, 28.0); }
    @Override void look(BoryaEntity who) { who.eyes().look2(hand, false); }
    @Override void open() { sentOffWindow(you); }
    @Override boolean supportsWindow() {
        return you instanceof ServerPlayer player && MineWindow.supported(player);
    }

    static final LessonPick<ItemStack> PICK = new LessonPick<ItemStack>() {
        ItemStack main(BoryaEntity who) { return who.getMainHandItem(); }
        ItemStack none() { return ItemStack.EMPTY; }
        boolean empty(ItemStack stack) { return stack.isEmpty(); }
        boolean owner(ItemStack stack) { return FormerOwnerPickaxe.she(stack); }
        boolean pick(ItemStack stack) { return stack.getItem() instanceof PickaxeItem; }
        int slots(BoryaEntity who) { return who.bag().getContainerSize(); }
        ItemStack item(BoryaEntity who, int i) { return who.bag().getItem(i); }
        String name(ItemStack stack) { return stack.getHoverName().getString(); }
        void stash(BoryaEntity who,ItemStack stack) {
            if (who.bag() instanceof SimpleContainer) {
                ItemStack remainder = ((SimpleContainer)who.bag()).addItem(stack.copy());
                who.setItemInHand(InteractionHand.MAIN_HAND, remainder.isEmpty() ? ItemStack.EMPTY : remainder);
            }
        }
        void display(BoryaEntity who,ItemStack stack) {
            who.setItemSlot(EquipmentSlot.OFFHAND, stack.copyWithCount(1));
            who.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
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

    static Vec3 whereHand(BoryaEntity who) {
        float corner2 = who.yBodyRot * (float) (Math.PI / 180.0);
        double AHEAD = 0.55;
        double LEFT = 0.3;
        return new Vec3(
            who.getX() - Mth.sin(corner2) * AHEAD + Mth.cos(corner2) * LEFT,
            who.getY() + who.getBbHeight() * 0.58,
            who.getZ() + Mth.cos(corner2) * AHEAD + Mth.sin(corner2) * LEFT
        );
    }

    @Override void celebrate(BoryaEntity who) {
        if (who.level() instanceof ServerLevel world3) {
            world3.sendParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
        }

        who.showLevelN();
        if (this.you != null) {
            this.you.displayClientMessage(Component.translatable("mcfriend.mine.level", new Object[]{MineProgress.levelN()}), true);
            this.you.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
            this.you.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 1.0F);
            this.you.displayClientMessage(Component.translatable("mcfriend.mine.learned").withStyle(ChatFormatting.GREEN), false);
        }

    }

    static void sentOffWindow(Player you) {
        if (you instanceof ServerPlayer player && MineWindow.supported(player)) {
            MineWindow.open(player);
            McFriend.LOGGER.info("Боря: учёба кирке — окно шахты у тебя");
        }
    }

    @Override void putAway(BoryaEntity who) {
        who.toolFor(Blocks.COAL_ORE.defaultBlockState());
        Gaze.release2(who, this.hand);
    }
}
