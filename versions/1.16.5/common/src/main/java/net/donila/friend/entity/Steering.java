package net.donila.friend.entity;

import net.donila.friend.entity.Hop;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;

final class Steering
extends MoveControl {
    boolean ownMove;

    Steering(MobEntity mob) {
        super(mob);
    }

    void move(float AHEAD, float aside, double speed) {
        this.forwardMovement = AHEAD;
        this.sidewaysMovement = aside;
        this.speed = speed;
        this.state = MoveControl.State.STRAFE;
        this.ownMove = true;
    }

    public void moveTo(double x, double y, double z, double speed) {
        super.moveTo(x, y, z, speed);
        if (this.afloat()) {
            this.state = MoveControl.State.MOVE_TO;
        }
    }

    @Override
    public void tick() { SteeringCycle.tick(this); }

    boolean jumping() { return state == MoveControl.State.JUMPING; }
    boolean moving() { return state == MoveControl.State.MOVE_TO; }
    boolean strafing() { return state == MoveControl.State.STRAFE; }
    void waitHere() { state = MoveControl.State.WAIT; }
    void resume() { state = MoveControl.State.MOVE_TO; }
    void vanillaTick() { super.tick(); }
    void clearStrafe() { entity.setSidewaysSpeed(0.0F); }
    boolean needless() { return Hop.needless(entity, targetY); }

    Hop hop() {
        return entity.getJumpControl() instanceof Hop ? (Hop)entity.getJumpControl() : null;
    }

    void applyStrafe() {
        entity.setMovementSpeed((float)(speed * entity.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED)));
        entity.setForwardSpeed(forwardMovement);
        entity.setSidewaysSpeed(sidewaysMovement);
    }

    boolean afloat() {
        return this.entity.isTouchingWater() || this.entity.isInLava() || this.entity.isClimbing();
    }
}

