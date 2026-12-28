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
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;

@ClientOnly
public final class BeingsInWindow extends WindowCast<Entity> {
    private static final BeingsInWindow CAST = new BeingsInWindow();

    private BeingsInWindow() {}

    static void accepted2(BoryaWindowBeings packet) { CAST.queue(packet); }
    static void tick() { CAST.advance(); }
    static List<Entity> whomGen() { return CAST.visible(); }
    static void clearAway() { CAST.clear(); }

    boolean available() { return Minecraft.getInstance().level != null; }
    boolean ready() { return available() && Minecraft.getInstance().screen instanceof BoryaWindowScreen; }
    Entity local(int number) { return Minecraft.getInstance().level.getEntity(number); }
    boolean matches(Entity entity, Being with) {
        return entity.level() == Minecraft.getInstance().level
            && BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(with.kind());
    }
    Entity create(Being with) { return withDoes(with, Minecraft.getInstance().level); }
    void store(Being with, Entity copies) {
        COPIES.put(with.number(), copies);
    }

    void hold(Entity copies) {
        copies.xo = copies.getX();
        copies.yo = copies.getY();
        copies.zo = copies.getZ();
        copies.yRotO = copies.getYRot();
        copies.xRotO = copies.getXRot();
        if (copies instanceof LivingEntity alive) {
            alive.yBodyRotO = alive.yBodyRot;
            alive.yHeadRotO = alive.yHeadRot;
            alive.oAttackAnim = alive.attackAnim;
            alive.calculateEntityAnimation(false);
        }
    }

    private static Entity withDoes(BoryaWindowBeings.Being with, ClientLevel world3) {
        if (with.profile() != null) {
            return new RemotePlayer(world3, with.profile());
        }

        EntityType<?> kind = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.get(with.kind());

        try {
            Entity copies = kind.create(world3);
            if (copies instanceof FallingBlockEntity) {
                ((FallingBlockAccess)copies).mcfriend$block(Block.stateById(with.special()));
            } else if (copies instanceof HangingEntity) {
                ((HangingAccess)copies).mcfriend$sides(Direction.from3DDataValue(with.special()));
            } else if (copies instanceof ExperienceOrb) {
                ((OrbAccess)copies).mcfriend$experience(with.special());
            }

            return copies;
        } catch (RuntimeException e) {
            return null;
        }
    }

    void update(Entity copies, Being with, boolean newName) {
        BoryaDoll.sync(copies, with.thing(), with.numbers());
        copies.xo = newName ? with.x() : copies.getX();
        copies.yo = newName ? with.y() : copies.getY();
        copies.zo = newName ? with.z() : copies.getZ();
        copies.yRotO = newName ? with.turns() : copies.getYRot();
        copies.xRotO = newName ? with.tilt() : copies.getXRot();
        copies.setPos(with.x(), with.y(), with.z());
        copies.setYRot(with.turns());
        copies.setXRot(with.tilt());
        copies.tickCount = with.tick();
        if (copies instanceof ItemEntity object) {
            ((ItemAgeAccess)object).mcfriend$age(with.tick());
        }

        if (copies instanceof LivingEntity alive) {
            alive.yBodyRotO = newName ? with.body() : alive.yBodyRot;
            alive.yHeadRotO = newName ? with.head() : alive.yHeadRot;
            alive.yBodyRot = with.body();
            alive.yHeadRot = with.head();
            alive.calculateEntityAnimation(false);
            alive.oAttackAnim = newName ? with.windup() : alive.attackAnim;
            alive.attackAnim = with.windup();
            alive.swingingArm = with.rightSide() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            alive.hurtTime = with.pain();
            alive.deathTime = with.deaths();
        }
    }
}
