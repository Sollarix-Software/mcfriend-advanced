package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

abstract class RestWorld {
    Identifier morningKind;

    public void morning(BoryaEntity who, Identifier kind) {
        morningKind = kind;
        schedule(who, Lines.NOT_SLEPT_WELL.equals(kind));
    }

    abstract void schedule(BoryaEntity who, boolean poorSleep);

    static int jitter(BoryaEntity who, int bound) {
        return who.getEntityWorld().random.nextInt(bound);
    }

    static boolean listener(BoryaEntity who, double radius) {
        return ErrandWorld.server(who) && who.getEntityWorld().getClosestPlayer(who, radius) != null;
    }

    static boolean night(BoryaEntity who) {
        return ErrandWorld.server(who) && Sleep.nights((ServerWorld) who.getEntityWorld());
    }

    static boolean bed(BoryaEntity who) {
        return Sleep.whereToLieDown((ServerWorld) who.getEntityWorld(), who) != null;
    }

    static boolean mineBed(BoryaEntity who) {
        return Sleep.bedInMine((ServerWorld) who.getEntityWorld(), who) != null;
    }
}
