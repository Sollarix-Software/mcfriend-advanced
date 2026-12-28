package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class RainTalk extends WeatherSpeech {
    public List<ResourceLocation> story() {
        return this.story;
    }

    public Vec3 streetNow() {
        return streetVisible() ? this.scene.point : null;
    }

    public Vec3 lookOnPrepPoint() {
        return this.lookOnPrepPoint;
    }

    public Player lookOnPrepYouDat() {
        return this.lookOnPrepYouDat;
    }
}

abstract class RainInputs {
    static boolean outsideRain(net.donila.friend.perception.Weather weather) { return weather.outsideRain() && !weather.stormImposed(); }
    final List<ResourceLocation> story = new ArrayList<>();
    ResourceLocation topic;
    Player lookOnPrepYouDat;
    Vec3 lookOnPrepPoint;

    static boolean rainingOnPlayer(BoryaEntity who) {
        Player you = who.nearbyOwner(WeatherSpeech.YOU_NEARBY);
        ServerLevel world3 = (ServerLevel) ErrandWorld.level(who);
        return you != null && (world3.isRainingAt(you.blockPosition()) || world3.isRainingAt(BlockPos.containing(you.getX(), you.getBoundingBox().maxY, you.getZ())));
    }

    static boolean lit(BoryaEntity who, BlockPos furnace) {
        BlockState block = ErrandWorld.level(who).getBlockState(furnace);
        return block.hasProperty(BlockStateProperties.LIT) && (Boolean)block.getValue(BlockStateProperties.LIT);
    }

    static final class View {
        private final BoryaEntity who;
        private final ServerLevel world;
        private final Vec3 eye;
        final BlockPos feet;
        Vec3 point;

        View(BoryaEntity who) {
            this.who = who;
            world = (ServerLevel)ErrandWorld.level(who);
            eye = who.getEyePosition();
            feet = ErrandWorld.block(who);
        }

        boolean roof() { return Shelter.underRoof(world, feet); }
        int height(int x, int z) { return world.getHeight(Types.MOTION_BLOCKING, x, z); }

        void sky(float tilt, double range) {
            point = eye.add(Vec3.directionFromRotation(tilt, who.getYHeadRot()).scale(range));
        }

        boolean look(double x, double z, double beyond) {
            Vec3 goal = new Vec3(x, eye.y, z);
            if (world.clip(new ClipContext(eye, goal, Block.VISUAL, Fluid.NONE, who)).getType() != HitResult.Type.MISS) return false;
            point = goal.add(goal.subtract(eye).normalize().scale(beyond));
            return true;
        }
    }

    static final class Skit {
        final ResourceLocation kind;
        Lines.Phrase f;
        final String whySo;
        RainTalk.Step step2;
        long with;
        Vec3 point;
        Player you;

        Skit(ResourceLocation kind, String whySo) {
            this.kind = kind;
            this.whySo = whySo;
        }

        boolean existsWhereTo() {
            return this.point != null || this.you != null;
        }
    }
}
