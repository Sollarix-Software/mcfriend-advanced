package net.donila.friend.entity;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;

final class Steering extends MoveControl {
    boolean ownMove;

    Steering(Mob mob) {
        super(mob);
    }

    void move(float AHEAD, float aside, double speed) {
        this.strafeForwards = AHEAD;
        this.strafeRight = aside;
        this.speedModifier = speed;
        this.operation = MoveControl.Operation.STRAFE;
        this.ownMove = true;
    }

    public void setWantedPosition(double x, double y, double z, double speed) {
        super.setWantedPosition(x, y, z, speed);
        if (this.afloat()) {
            this.operation = MoveControl.Operation.MOVE_TO;
        }
    }

    @Override
    public void tick() { SteeringCycle.tick(this); }

    boolean jumping() { return operation == MoveControl.Operation.JUMPING; }
    boolean moving() { return operation == MoveControl.Operation.MOVE_TO; }
    boolean strafing() { return operation == MoveControl.Operation.STRAFE; }
    void waitHere() { operation = MoveControl.Operation.WAIT; }
    void resume() { operation = MoveControl.Operation.MOVE_TO; }
    void vanillaTick() { super.tick(); }
    void clearStrafe() { mob.setXxa(0.0F); }
    boolean needless() { return Hop.needless(mob, wantedY); }

    Hop hop() {
        return mob.getJumpControl() instanceof Hop ? (Hop)mob.getJumpControl() : null;
    }

    void applyStrafe() {
        mob.setSpeed((float)(speedModifier * mob.getAttributeValue(Attributes.MOVEMENT_SPEED)));
        mob.setZza(strafeForwards);
        mob.setXxa(strafeRight);
    }

    boolean afloat() {
        return this.mob.isInWater() || this.mob.isInLava() || this.mob.onClimbable();
    }
}
