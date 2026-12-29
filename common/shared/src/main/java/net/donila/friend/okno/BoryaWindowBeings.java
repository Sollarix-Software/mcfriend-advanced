package net.donila.friend.okno;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

public record BoryaWindowBeings(List<BoryaWindowBeings.Being> who2) implements WirePacket {
    public static final PacketKind<BoryaWindowBeings> KIND = new PacketKind<>(
        BoryaWindowBeings.class, McFriend.id("borya_window_beings"), BoryaWindowBeings::written2, BoryaWindowBeings::readIt);
    public static final double AROUND = NearbyScene.RANGE;
    public static final int NOT_MORE = NearbyScene.LIMIT;

    public static BoryaWindowBeings from(BoryaEntity borya, WorldAroundBorya.Sent viewer) {
        return nearby(borya).visibleTo(viewer);
    }

    static Scene nearby(BoryaEntity borya) {
        AABB where = borya.getBoundingBox().inflate(AROUND);
        List<Entity> nearby = borya.level()
            .getEntities(
                borya,
                where,
                ex -> !ex.isRemoved()
                    && !ex.isSpectator()
                    && ex.getType() != EntityType.MARKER
                    && ex.getType() != EntityType.INTERACTION
                    && ex.getType() != EntityType.AREA_EFFECT_CLOUD
            );
        return new Scene(nearby, borya);
    }

    // Only shared for this tick. Each viewer has its own visibility history.
    static final class Scene extends NearbyScene<Entity> {
        Scene(List<Entity> nearby, BoryaEntity borya) {
            super(nearby, e -> e instanceof LivingEntity, borya::distanceToSqr,
                BoryaWindowBeings::tookOff, Entity::getX, Entity::getY, Entity::getZ);
        }
    }

    static BoryaWindowBeings.Being tookOff(Entity e) {
        if (e instanceof LivingEntity alive) {
            return tookOffAlive(alive);
        } else {
            WindowFields fields = WindowFields.capture(e);
            return new BoryaWindowBeings.Being(
                e.getId(),
                BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()),
                e.getX(),
                e.getY(),
                e.getZ(),
                e.getYRot(),
                e.getXRot(),
                e.getYRot(),
                e.getYRot(),
                e.tickCount,
                fields.values(),
                fields.equipment(),
                0.0F,
                true,
                0,
                0,
                null,
                special(e)
            );
        }
    }

    static int special(Entity e) {
        if (e instanceof FallingBlockEntity falls) {
            return Block.getId(falls.getBlockState());
        } else if (e instanceof HangingEntity hangs) {
            return hangs.getDirection().get3DDataValue();
        } else {
            return e instanceof ExperienceOrb bead ? bead.getValue() : 0;
        }
    }

    static BoryaWindowBeings.Being tookOffAlive(LivingEntity e) {
        WindowFields fields = WindowFields.capture(e);
        return new BoryaWindowBeings.Being(
            e.getId(),
            BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()),
            e.getX(),
            e.getY(),
            e.getZ(),
            e.getYRot(),
            e.getXRot(),
            e.yBodyRot,
            e.yHeadRot,
            e.tickCount,
            fields.values(),
            fields.equipment(),
            e.attackAnim,
            e.swingingArm != InteractionHand.OFF_HAND,
            e.hurtTime,
            e.deathTime,
            e instanceof Player player ? player.getGameProfile() : null,
            0
        );
    }

    private static void written2(FriendlyByteBuf buf, BoryaWindowBeings with) {
        if (with.who2.size() > NOT_MORE) throw new io.netty.handler.codec.EncoderException("Too many window entities");
        buf.writeVarInt(with.who2.size());

        for (BoryaWindowBeings.Being toward : with.who2) {
            buf.writeVarInt(toward.number);
            buf.writeResourceLocation(toward.kind);
            buf.writeDouble(toward.x);
            buf.writeDouble(toward.y);
            buf.writeDouble(toward.z);
            buf.writeFloat(toward.turns);
            buf.writeFloat(toward.tilt);
            buf.writeFloat(toward.body);
            buf.writeFloat(toward.head);
            buf.writeVarInt(toward.tick);

            WindowFields.write(buf, toward.numbers, toward.thing);

            buf.writeFloat(toward.windup);
            buf.writeBoolean(toward.rightSide);
            buf.writeVarInt(toward.pain);
            buf.writeVarInt(toward.deaths);
            buf.writeBoolean(toward.profile != null);
            if (toward.profile != null) {
                WindowData.write(buf, toward.profile);
            }

            buf.writeVarInt(toward.special);
        }
    }

    static BoryaWindowBeings readIt(FriendlyByteBuf buf) {
        int howMany = buf.readVarInt();
        if (howMany < 0 || howMany > NOT_MORE) {
            throw new io.netty.handler.codec.DecoderException("Invalid window entity count " + howMany);
        }
        List<BoryaWindowBeings.Being> who2 = new ArrayList<>(howMany);

        for (int n = 0; n < howMany; n++) {
            int number = buf.readVarInt();
            ResourceLocation kind = buf.readResourceLocation();
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            float turns = buf.readFloat();
            float tilt = buf.readFloat();
            float body = buf.readFloat();
            float head = buf.readFloat();
            int tick = buf.readVarInt();
            WindowFields fields = WindowFields.read(buf);
            float windup = buf.readFloat();
            boolean rightSide = buf.readBoolean();
            int pain = buf.readVarInt();
            int deaths = buf.readVarInt();
            GameProfile profile = buf.readBoolean() ? WindowData.profile(buf) : null;
            int special = buf.readVarInt();
            who2.add(
                new BoryaWindowBeings.Being(
                    number, kind, x, y, z, turns, tilt, body, head, tick, fields.values(), fields.equipment(), windup, rightSide, pain, deaths, profile, special
                )
            );
        }

        return new BoryaWindowBeings(who2);
    }

    public PacketKind<?> kind() {
        return KIND;
    }

    public record Being(
        int number,
        ResourceLocation kind,
        double x,
        double y,
        double z,
        float turns,
        float tilt,
        float body,
        float head,
        int tick,
        List<DataValue<?>> numbers,
        List<ItemStack> thing,
        float windup,
        boolean rightSide,
        int pain,
        int deaths,
        GameProfile profile,
        int special
    ) {
    }
}
