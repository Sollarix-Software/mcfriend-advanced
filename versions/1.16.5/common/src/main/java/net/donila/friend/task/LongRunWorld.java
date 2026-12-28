package net.donila.friend.task;

import java.util.ArrayDeque;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public abstract class LongRunWorld {
    long run;
    long stands;
    boolean second;
    final ArrayDeque<Vec3d> youWas = new ArrayDeque<>();

    static boolean running(BoryaEntity who, PlayerEntity you) {
        return you.isSprinting() && !you.isTouchingWater() && !you.hasVehicle()
            && !you.isFallFlying() && !you.abilities.flying
            && !Where.underGround((ServerWorld)who.getEntityWorld(), you.getBlockPos());
    }

    public void save(NbtCompound tag) {
        tag.putLong("ДолгийБег", this.run);
        tag.putLong("ДолгийБегСтоим", this.stands);
        tag.putBoolean("ДолгийБегВторой", this.second);
    }

    public void load(NbtCompound tag) {
        this.run = tag.getLong("ДолгийБег");
        this.stands = tag.getLong("ДолгийБегСтоим");
        this.second = tag.getBoolean("ДолгийБегВторой");
        this.youWas.clear();
    }
}
