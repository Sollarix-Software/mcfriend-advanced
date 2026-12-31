package net.donila.friend.wheel;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.LiteralText;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeMemory;
import net.minecraft.block.Blocks;
import net.donila.friend.task.OwnMine;
import net.donila.friend.wheel.WheelAsk;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.donila.friend.wood.Request;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public final class Wheel extends WheelRules {

    static final boolean CLASSIC = true;
    static final String REVIVE = "воскресить";
    static final String FINISH = "шахта_закончить";
    static final String APOLOGY = "friendship_apology";
    static final String INTERACTION = "";
    public static final String ASKED = "Попросить…";

    public static boolean firstMinuteOnPrepWall;
    private static final boolean ON_PREP_WALL = System.getProperty("fabric-api.gametest") != null;

    private Wheel() {
    }

    public static BoryaEntity nearest2(ServerPlayerEntity player) {
        return (BoryaEntity)player.getServerWorld().getEntitiesByType(ModEntities.BORYA, b -> b.isAlive() && ((BoryaEntity)b).allowsControl(player) && b.squaredDistanceTo((Entity)player) <= 16384.0).stream().min(Comparator.comparingDouble(arg_0 -> ((ServerPlayerEntity)player).squaredDistanceTo(arg_0))).orElse(null);
    }

    public static BlockPos bed(ServerPlayerEntity player, long look) {
        if (look == Long.MIN_VALUE) {
            return null;
        }
        BlockPos where = BlockPos.fromLong((long)look);
        ServerWorld world3 = player.getServerWorld();
        if (!world3.canSetBlock(where) || new Vec3d(player.getX(), player.getEyeY(), player.getZ()).distanceTo(Vec3d.ofCenter(where)) > 6.0) {
            return null;
        }
        BlockState s = world3.getBlockState(where);
        if (!(s.getBlock() instanceof BedBlock)) {
            return null;
        }
        return s.get((Property)BedBlock.PART) == BedPart.HEAD ? where : where.offset((Direction)s.get((Property)BedBlock.FACING));
    }

    static int entityId(BoryaEntity who) { return who.getEntityId(); }
    static UUID uuid(BoryaEntity borya) { return borya.getUuid(); }

    public static boolean guestProfile(ServerPlayerEntity player) {
        return WheelMenu.guestProfile(new Session(player, null));
    }

    static BoryaEntity selectForWindow(ServerPlayerEntity player) {
        return WheelMenu.select(new Session(player, null));
    }

    public static BoryaEntity takeSelection(ServerPlayerEntity player) {
        return WheelMenu.take(new Session(player, null));
    }

    public static boolean chooseFromWindow(ServerPlayerEntity player, WheelPick choice) {
        return WheelMenu.fromWindow(new Session(player, null), choice);
    }

    public static List<WheelShow.Answer> answer(ServerPlayerEntity player, BoryaEntity borya, BlockPos bed) {
        return WheelMenu.answers(new Session(player, bed), borya);
    }

    public static void opens2(ServerPlayerEntity player, WheelAsk request) {
        WheelMenu.open(new Session(player, null), request);
    }

    public static boolean choice(ServerPlayerEntity player, WheelPick choice) {
        return WheelMenu.choose(new Session(player, null), choice, nearest2(player));
    }

    static void inMine(ServerPlayerEntity player, BoryaEntity borya, List<WheelShow.Answer> answers, String conduct, String wait) {
        WheelMenu.mine(new Session(player, null), borya, answers, conduct, wait);
    }

    static boolean assignHome(ServerPlayerEntity player, BoryaEntity borya) {
        return WheelMenu.assignHome(new Session(player, null), borya);
    }

    public static boolean waitAnswer(BoryaEntity borya) {
        Request r2 = borya.firewood();
        return awaiting(borya, r2);
    }

    public static boolean canOrderMine(PlayerEntity player, BoryaEntity borya) {
        if (!borya.allowsControl(player) || !player.isAlive() || player.isSpectator() || player.getEntityWorld() != borya.getEntityWorld()) return false;
        return WheelMenu.ownsHome(borya, player.getUuid());
    }

    static boolean inMineBegan(ServerPlayerEntity player, BoryaEntity borya, OwnMine.Goal goal) {
        if (!canOrderMine(player, borya) || borya.ownMine().preparing()) return false;
        net.donila.friend.task.MinePrep.prepare(borya, player.getUuid(), goal);
        return true;
    }

    public static void inMineIWillGo(BoryaEntity borya, UUID whose, long now2, OwnMine.Goal goal) {
        WheelActions.inMineIWillGo(borya, whose, now2, goal);
    }

    static String early(BoryaEntity borya, int which) {
        ServerWorld world3;
        World world;
        if (ON_PREP_WALL && !firstMinuteOnPrepWall || !((world = borya.getEntityWorld()) instanceof ServerWorld) || (world3 = (ServerWorld)world).getTime() >= 3600L) {
            return "";
        }
        return Wheel.signature(world3.getSeed(), which);
    }

    static final class Session {
        final ServerPlayerEntity player;
        final BlockPos position;
        final BlockPos.Mutable cursor = new BlockPos.Mutable();
        BlockPos bed, target, table;
        final ServerWorld level;
        final UUID owner;
        final long now;
        final String orders = ASKED;
        Identifier angry;

        Session(ServerPlayerEntity player, BlockPos bed) {
            this.player = player;
            this.bed = bed;
            this.level = player.getServerWorld();
            this.position = player.getBlockPos();
            this.owner = player.getUuid();
            this.now = level.getTime();
        }

        BoryaEntity pointed() {
            Vec3d start = new Vec3d(player.getX(), player.getEyeY(), player.getZ());
            Vec3d end = start.add(player.getRotationVec(1.0F).multiply(HAND));
            return level.getEntitiesByClass(BoryaEntity.class, player.getBoundingBox().expand(HAND),
                b -> b.isAlive() && distanceSquared(b) <= HAND * HAND && player.canSee(b)
                    && b.getBoundingBox().expand(0.1).raycast(start, end).isPresent()).stream()
                .min(Comparator.comparingDouble(this::distanceSquared)).orElse(null);
        }
        boolean visible(BoryaEntity who) { return player.canSee(who); }
        static Session online(BoryaEntity who, UUID id) {
            ServerPlayerEntity target = who.getEntityWorld().getServer().getPlayerManager().getPlayer(id);
            return target == null ? null : new Session(target, null);
        }
        java.util.Map<UUID, String> players() {
            java.util.Map<UUID, String> current = new java.util.LinkedHashMap<>();
            for (ServerPlayerEntity other : level.getServer().getPlayerManager().getPlayerList()) {
                if (!other.isSpectator()) current.put(other.getUuid(), other.getName().getString());
            }
            return current;
        }
        void tell(UUID target, String text) {
            ServerPlayerEntity other = level.getServer().getPlayerManager().getPlayer(target);
            if (other != null) other.sendMessage(new LiteralText(net.donila.friend.talk.PlayerLanguage.tr(other, text)), false);
        }

        boolean day() { return level.isDay(); }
        boolean night() { return level.isNight(); }
        void stopped(BoryaEntity borya) { }

        void look(long packed) {
            bed = Wheel.bed(player, packed);
            target(packed);
        }

        BoryaEntity find(UUID id) {
            Object entity = level.getEntity(id);
            return entity instanceof BoryaEntity ? (BoryaEntity)entity : null;
        }

        void target(long packed) { target = BlockPos.fromLong(packed); }
        boolean sameWorld(BoryaEntity borya) { return level == borya.getEntityWorld(); }
        double distanceSquared(BoryaEntity borya) { return player.squaredDistanceTo(borya); }
        void nearby() { player.sendMessage(new net.minecraft.text.TranslatableText("mcfriend.order.nearby"), true); }
        void message(String text) { player.sendMessage(new LiteralText(text), true); }
        boolean revive(BoryaEntity borya) { return borya.revive(player); }
        boolean torches() { return player.inventory.count(net.minecraft.item.Items.TORCH) > 0; }
        String status(OwnMine mine) { return mine.wheelStatus(); }
        boolean onSurface() { return true; }
        HomeMemory.Home destination(BoryaEntity borya) { return borya.home().home(); }
        boolean recovery(String id) { return false; }
        boolean chooseRecovery(BoryaEntity borya, String id) { return false; }
        void recoveryOptions(BoryaEntity borya, List<WheelShow.Answer> options) {}
        boolean oreOffer(BoryaEntity borya) { return false; }
        void answerOre(BoryaEntity borya, boolean yes) {}

        boolean tableAt(int x, int y, int z) {
            BlockPos p = cursor.set(position.getX() + x, position.getY() + y, position.getZ() + z);
            if (!level.getChunkManager().isChunkLoaded(p.getX() >> 4, p.getZ() >> 4)
                || level.getBlockState(p).getBlock() != Blocks.CRAFTING_TABLE) return false;
            table = p.toImmutable();
            return true;
        }
    }
}
