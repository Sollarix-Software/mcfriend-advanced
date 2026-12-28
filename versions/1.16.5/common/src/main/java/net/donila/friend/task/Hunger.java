package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Formatting;

public final class Hunger extends HungerRoutine<ServerWorld> {
    @Override ServerWorld serverWorld(BoryaEntity who) {
        return who.getEntityWorld() instanceof ServerWorld ? (ServerWorld) who.getEntityWorld() : null;
    }

    @Override long time(ServerWorld world) { return world.getTime(); }
    @Override int age(BoryaEntity who) { return who.age; }
    @Override boolean tagged(BoryaEntity who, String tag) { return who.getScoreboardTags().contains(tag); }
    @Override int random(BoryaEntity who, int bound) { return who.getEntityWorld().random.nextInt(bound); }
    @Override boolean nearby(BoryaEntity who, ServerWorld world) { return Eat.nearby(who, world) != null; }
    @Override String itemName(BoryaEntity.PickedUp pickup) { return pickup.what().getName().getString(); }
    @Override UUID giver(BoryaEntity.PickedUp pickup) { return pickup.offFrom().getUuid(); }

    @Override boolean visiblePlayer(BoryaEntity who, ServerWorld world, double range) {
        PlayerEntity you = world.getClosestPlayer(who.getX(), who.getY(), who.getZ(), range, player -> !player.isSpectator() && player.isAlive());
        return you != null && who.canSee(you);
    }

    @Override void report(ServerWorld world3) {
        for (ServerPlayerEntity you : world3.getServer().getPlayerManager().getPlayerList()) {
            you.sendMessage(new TranslatableText("mcfriend.hungry").formatted(Formatting.RED), false);
        }
    }

    @Override void starve(BoryaEntity who, float amount) {
        who.damage(DamageSource.STARVE, amount);
    }

    public void answerNo(PlayerEntity you) { declined(you.getUuid()); }
    public void save(NbtCompound tag) { writeHunger(new CompanionTag(tag)); }
    public void load(NbtCompound tag, long now) { readHunger(new CompanionTag(tag), now); }
}
