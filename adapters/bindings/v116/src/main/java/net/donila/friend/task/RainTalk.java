package net.donila.friend.task;
import net.donila.friend.shim.Vecs;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Shelter;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.RaycastContext;

public final class RainTalk extends WeatherSpeech {
    public List<Identifier> story() {
        return this.story;
    }

    public Vec3d streetNow() {
        return streetVisible() ? this.scene.point : null;
    }

    public Vec3d lookOnPrepPoint() {
        return this.lookOnPrepPoint;
    }

    public PlayerEntity lookOnPrepYouDat() {
        return this.lookOnPrepYouDat;
    }
}

abstract class RainInputs {
    static boolean outsideRain(net.donila.friend.perception.Weather weather) { return weather.outsideRain(); }
    final List<Identifier> story = new ArrayList<>();
    Identifier topic;
    PlayerEntity lookOnPrepYouDat;
    Vec3d lookOnPrepPoint;

    static boolean rainingOnPlayer(BoryaEntity who) {
        PlayerEntity you = who.nearbyOwner(WeatherSpeech.YOU_NEARBY);
        ServerWorld world3 = (ServerWorld) ErrandWorld.level(who);
        return you != null && (world3.hasRain(you.getBlockPos()) || world3.hasRain(new BlockPos((double)you.getX(), (double)you.getBoundingBox().maxY, (double)you.getZ())));
    }

    static boolean lit(BoryaEntity who, BlockPos furnace) {
        BlockState block = ErrandWorld.level(who).getBlockState(furnace);
        return block.contains((Property)Properties.LIT) && ((Boolean)block.get((Property)Properties.LIT)).booleanValue();
    }

    static final class View {
        private final BoryaEntity who;
        private final ServerWorld world;
        private final Vec3d eye;
        final BlockPos feet;
        Vec3d point;

        View(BoryaEntity who) {
            this.who = who;
            world = (ServerWorld)ErrandWorld.level(who);
            eye = new Vec3d(who.getX(), who.getEyeY(), who.getZ());
            feet = ErrandWorld.block(who);
        }

        boolean roof() { return Shelter.underRoof(world, feet); }
        int height(int x, int z) { return world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z); }

        void sky(float tilt, double range) {
            point = eye.add(Vecs.fromPolar(tilt, who.getHeadYaw()).multiply(range));
        }

        boolean look(double x, double z, double beyond) {
            Vec3d goal = new Vec3d(x, eye.y, z);
            if (world.raycast(new RaycastContext(eye, goal, RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, who)).getType() != HitResult.Type.MISS) return false;
            point = goal.add(goal.subtract(eye).normalize().multiply(beyond));
            return true;
        }
    }

    static final class Skit {
        final Identifier kind;
        Lines.Phrase f;
        final String whySo;
        WeatherSpeech.Step step2;
        long with;
        Vec3d point;
        PlayerEntity you;

        Skit(Identifier kind, String whySo) {
            this.kind = kind;
            this.whySo = whySo;
        }

        boolean existsWhereTo() {
            return this.point != null || this.you != null;
        }
    }
}
