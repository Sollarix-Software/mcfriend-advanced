package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class Hunger extends HungerRoutine<ServerLevel> {
    @Override ServerLevel serverWorld(BoryaEntity who) {
        return who.level() instanceof ServerLevel ? (ServerLevel) who.level() : null;
    }

    @Override long time(ServerLevel world) { return world.getGameTime(); }
    @Override int age(BoryaEntity who) { return who.tickCount; }
    @Override boolean tagged(BoryaEntity who, String tag) { return who.getTags().contains(tag); }
    @Override int random(BoryaEntity who, int bound) { return who.getRandom().nextInt(bound); }
    @Override boolean nearby(BoryaEntity who, ServerLevel world) { return Eat.nearby(who, world) != null; }
    @Override String itemName(BoryaEntity.PickedUp pickup) { return pickup.what().getHoverName().getString(); }
    @Override UUID giver(BoryaEntity.PickedUp pickup) { return pickup.offFrom().getUUID(); }

    @Override boolean visiblePlayer(BoryaEntity who, ServerLevel world, double range) {
        Player you = world.getNearestPlayer(who.getX(), who.getY(), who.getZ(), range, player -> !player.isSpectator() && player.isAlive());
        return you != null && who.hasLineOfSight(you);
    }

    @Override void report(ServerLevel world3) {
        for (ServerPlayer you : world3.getServer().getPlayerList().getPlayers()) {
            you.displayClientMessage(Component.translatable("mcfriend.hungry").withStyle(ChatFormatting.RED), false);
        }
    }

    @Override void starve(BoryaEntity who, float amount) {
        who.hurt(who.damageSources().starve(), amount);
    }

    public void answerNo(Player you) { declined(you.getUUID()); }
    public void save(CompoundTag tag) { writeHunger(new CompanionTag(tag)); }
    public void load(CompoundTag tag, long now) { readHunger(new CompanionTag(tag), now); }
}
