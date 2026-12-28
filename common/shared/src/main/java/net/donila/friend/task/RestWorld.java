package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

abstract class RestWorld {
    ResourceLocation morningKind;

    public void morning(BoryaEntity who, ResourceLocation kind) {
        morningKind = kind;
        schedule(who, Lines.NOT_SLEPT_WELL.equals(kind));
    }

    abstract void schedule(BoryaEntity who, boolean poorSleep);

    static int jitter(BoryaEntity who, int bound) {
        return who.getRandom().nextInt(bound);
    }

    static boolean listener(BoryaEntity who, double radius) {
        return ErrandWorld.server(who) && who.level().getNearestPlayer(who, radius) != null;
    }

    static boolean night(BoryaEntity who) {
        return ErrandWorld.server(who) && Sleep.nights((ServerLevel) who.level());
    }

    static boolean bed(BoryaEntity who) {
        return Sleep.whereToLieDown((ServerLevel) who.level(), who) != null;
    }

    static boolean mineBed(BoryaEntity who) {
        return Sleep.bedInMine((ServerLevel) who.level(), who) != null;
    }
}
