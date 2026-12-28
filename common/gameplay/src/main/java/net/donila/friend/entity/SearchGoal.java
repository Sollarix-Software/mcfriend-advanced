package net.donila.friend.entity;

/** Walk a short stretch, pause to scan five sectors and retry if no path is available. */
public class SearchGoal extends SearchControl {
    private boolean travelling;
    private int walkTicks;
    private boolean pausing;
    private int turnStep;
    private float wantedBodyYaw;
    private int holdTicks;
    private float headOffset;
    private float headPitch;
    private int aimTicks;
    private boolean looked;

    public SearchGoal(FriendEntity friend) { super(friend); }

    @Override boolean eligible() {
        return friend.isWorking() && friend.getMiningTarget() == null;
    }

    public void start() {
        this.pausing = false;
        this.walkTicks = 0;
        this.aimTicks = 0;
        this.headOffset = 0.0F;
        this.headPitch = 10.0F;
        this.pickDestination();
    }

    public void stop() {
        this.friend.getNavigation().stop();
        travelling = false;
    }

    public void tick() {
        if (this.pausing) {
            this.lookAround();
        } else {
            this.walk();
        }

        this.holdGaze();
    }

    private void walk() {
        this.walkTicks++;
        if ((!travelling || stopped()) && !this.pickDestination()) {
            this.beginLookAround();
        } else if (this.walkTicks > 160) {
            this.beginLookAround();
        } else {
            if (--this.aimTicks <= 0) {
                this.headOffset = (this.friend.getRandom().nextFloat() - 0.5F) * 2.0F * 60.0F;
                this.headPitch = pitch(friend.getRandom().nextInt(4));
                this.aimTicks = 12 + this.friend.getRandom().nextInt(10);
                this.looked = false;
            }
        }
    }

    private boolean pickDestination() {
        travelling = tryWalking(12, 5) || tryWalking(4, 2);
        return travelling;
    }

    private void beginLookAround() {
        this.pausing = true;
        this.turnStep = 0;
        this.holdTicks = 0;
        this.headOffset = 0.0F;
        this.friend.getNavigation().stop();
        this.nextTurn();
    }

    static float delta(float current, float target) {
        float change = (target - current) % 360.0F;
        if (change >= 180.0F) change -= 360.0F;
        if (change < -180.0F) change += 360.0F;
        return change;
    }

    private void lookAround() {
        float current = yaw();
        float diff = delta(current, wantedBodyYaw);
        if (Math.abs(diff) > 2.0F) {
            face(current + Math.max(-7.0F, Math.min(7.0F, diff)));
            looked = false;
        } else if (--holdTicks <= 0) {
            if (++turnStep >= 5) {
                walkTicks = 0;
                aimTicks = 0;
                if (pickDestination()) pausing = false;
                else turnStep = 0;
            } else nextTurn();
        }
    }

    private void nextTurn() {
        float jitter = (this.friend.getRandom().nextFloat() - 0.5F) * 24.0F;
        this.wantedBodyYaw = yaw() + 72.0F + jitter;
        this.headPitch = pitch(friend.getRandom().nextInt(4));
        this.holdTicks = 8 + this.friend.getRandom().nextInt(8);
        this.looked = false;
    }

    static float pitch(int roll) { return roll == 0 ? -8.0F : roll == 1 ? 30.0F : 14.0F; }

    private void holdGaze() {
        float yaw = yaw() + headOffset;
        double radYaw = Math.toRadians(yaw);
        double radPitch = Math.toRadians(headPitch);
        double horizontal = Math.cos(radPitch) * 8.0;
        gaze(friend.getX() - Math.sin(radYaw) * horizontal, friend.getEyeY() - Math.sin(radPitch) * 8.0,
            friend.getZ() + Math.cos(radYaw) * horizontal);
        if (!looked && Math.abs(delta(head(), yaw)) < 12.0F) {
            looked = true;
            friend.requestLook();
        }
    }
}
