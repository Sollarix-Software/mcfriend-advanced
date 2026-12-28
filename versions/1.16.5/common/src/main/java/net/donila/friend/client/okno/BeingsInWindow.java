package net.donila.friend.client.okno;

import net.donila.friend.platform.ClientOnly;

import java.util.List;
import net.donila.friend.okno.BoryaDoll;
import net.donila.friend.okno.BoryaWindowBeings.Being;
import net.donila.friend.mixin.FallingBlockAccess;
import net.donila.friend.mixin.HangingAccess;
import net.donila.friend.mixin.ItemAgeAccess;
import net.donila.friend.mixin.OrbAccess;
import net.donila.friend.okno.BoryaWindowBeings;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

@ClientOnly
public final class BeingsInWindow extends WindowCast<Entity> {
    private static final BeingsInWindow CAST = new BeingsInWindow();

    private BeingsInWindow() {}

    static void accepted2(BoryaWindowBeings packet) { CAST.queue(packet); }
    static void tick() { CAST.advance(); }
    static List<Entity> whomGen() { return CAST.visible(); }
    static void clearAway() { CAST.clear(); }

    boolean available() { return MinecraftClient.getInstance().world != null; }
    boolean ready() { return available() && MinecraftClient.getInstance().currentScreen instanceof BoryaWindowScreen; }
    Entity local(int number) { return MinecraftClient.getInstance().world.getEntityById(number); }
    boolean matches(Entity entity, Being with) {
        return entity.getEntityWorld() == MinecraftClient.getInstance().world
            && Registry.ENTITY_TYPE.getId(entity.getType()).equals(with.kind());
    }
    Entity create(Being with) { return withDoes(with, MinecraftClient.getInstance().world); }
    void store(Being with, Entity copies) {
        COPIES.put(with.number(), copies);
    }

    void hold(Entity copies) {
        copies.prevX = copies.getX();
        copies.prevY = copies.getY();
        copies.prevZ = copies.getZ();
        copies.prevYaw = copies.yaw;
        copies.prevPitch = copies.pitch;
        if (copies instanceof LivingEntity) {
            LivingEntity alive = (LivingEntity)copies;
            alive.prevBodyYaw = alive.bodyYaw;
            alive.prevHeadYaw = alive.headYaw;
            alive.lastHandSwingProgress = alive.handSwingProgress;
            BoryaDoll.updateLimbs(alive);
        }
    }

    private static Entity withDoes(BoryaWindowBeings.Being with, ClientWorld world3) {
        if (with.profile() != null) {
            return new OtherClientPlayerEntity(world3, with.profile());
        }
        EntityType<?> kind = (EntityType<?>)Registry.ENTITY_TYPE.get(with.kind());
        try {
            Entity copies = kind.create((World)world3);
            if (copies instanceof FallingBlockEntity) {
                ((FallingBlockAccess)copies).mcfriendBlock(Block.getStateFromRawId(with.special()));
            } else if (copies instanceof AbstractDecorationEntity) {
                ((HangingAccess)copies).mcfriendSides(Direction.byId(with.special()));
            } else if (copies instanceof ExperienceOrbEntity) {
                ((OrbAccess)copies).mcfriendExperience(with.special());
            }
            return copies;
        }
        catch (RuntimeException e) {
            return null;
        }
    }

    void update(Entity copies, Being with, boolean newName) {
        BoryaDoll.sync(copies, with.thing(), with.numbers());
        copies.prevX = newName ? with.x() : copies.getX();
        copies.prevY = newName ? with.y() : copies.getY();
        copies.prevZ = newName ? with.z() : copies.getZ();
        copies.prevYaw = newName ? with.turns() : copies.yaw;
        copies.prevPitch = newName ? with.tilt() : copies.pitch;
        copies.setPosition(with.x(), with.y(), with.z());
        copies.yaw = with.turns();
        copies.pitch = with.tilt();
        copies.age = with.tick();
        if (copies instanceof ItemEntity) {
            ItemEntity object = (ItemEntity)copies;
            ((ItemAgeAccess)object).mcfriendAge(with.tick());
        }
        if (copies instanceof LivingEntity) {
            LivingEntity alive = (LivingEntity)copies;
            alive.prevBodyYaw = newName ? with.body() : alive.bodyYaw;
            alive.prevHeadYaw = newName ? with.head() : alive.headYaw;
            alive.bodyYaw = with.body();
            alive.headYaw = with.head();
            BoryaDoll.updateLimbs(alive);
            alive.lastHandSwingProgress = newName ? with.windup() : alive.handSwingProgress;
            alive.handSwingProgress = with.windup();
            alive.preferredHand = with.rightSide() ? Hand.MAIN_HAND : Hand.OFF_HAND;
            alive.hurtTime = with.pain();
            alive.deathTime = with.deaths();
        }
    }
}
