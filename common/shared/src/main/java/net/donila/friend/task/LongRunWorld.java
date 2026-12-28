package net.donila.friend.task;

import java.util.ArrayDeque;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public abstract class LongRunWorld {
    long run;
    long stands;
    boolean second;
    final ArrayDeque<Vec3> youWas = new ArrayDeque<>();

    static boolean running(BoryaEntity who, Player you) {
        return you.isSprinting() && !you.isInWater() && !you.isPassenger()
            && !you.isFallFlying() && !you.getAbilities().flying
            && !Where.underGround((ServerLevel)who.level(), you.blockPosition());
    }

    public void save(CompoundTag tag) {
        tag.putLong("ДолгийБег", this.run);
        tag.putLong("ДолгийБегСтоим", this.stands);
        tag.putBoolean("ДолгийБегВторой", this.second);
    }

    public void load(CompoundTag tag) {
        this.run = tag.getLong("ДолгийБег");
        this.stands = tag.getLong("ДолгийБегСтоим");
        this.second = tag.getBoolean("ДолгийБегВторой");
        this.youWas.clear();
    }
}
