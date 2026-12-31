package net.donila.friend.wheel;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.recovery.RecoveryModule;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.LeadHome;
import net.donila.friend.task.OwnMine;
import net.donila.friend.wood.Request;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

public final class Wheel extends WheelRules {

    static final boolean CLASSIC = false;
    static final String REVIVE = "оживить";
    static final String FINISH = "шахта_хватит";
    static final String APOLOGY = "извиниться";
    public static final String LEAD_HOME = "вести_домой";
    public static final String STOP_GUIDING = "хватит_вести";
    public static final String OUR_HOME = "наш_дом";
    public static final String INTERACTION = "Действие…";
    public static final String ASKED = "Поручения…";

    public static boolean firstMinuteOnPrepWall;
    private static final boolean ON_PREP_WALL = System.getProperty("fabric-api.gametest") != null;

    private Wheel() {
    }

    public static BoryaEntity nearest2(ServerPlayer player) {
        return player.serverLevel()
            .getEntities(ModEntities.BORYA, b -> b.isAlive() && b.allowsControl(player) && b.distanceToSqr(player) <= 16384.0)
            .stream()
            .min(Comparator.comparingDouble(player::distanceToSqr))
            .orElse(null);
    }

    public static BlockPos bed(ServerPlayer player, long look) {
        if (look == Long.MIN_VALUE) {
            return null;
        }

        BlockPos where = BlockPos.of(look);
        ServerLevel world3 = player.serverLevel();
        if (world3.isLoaded(where) && !(player.getEyePosition().distanceTo(where.getCenter()) > 6.0)) {
            BlockState s = world3.getBlockState(where);
            if (!(s.getBlock() instanceof BedBlock)) {
                return null;
            } else {
                return s.getValue(BedBlock.PART) == BedPart.HEAD ? where : where.relative((Direction)s.getValue(BedBlock.FACING));
            }
        } else {
            return null;
        }
    }

    static int entityId(BoryaEntity who) { return who.getId(); }
    static UUID uuid(BoryaEntity borya) { return borya.getUUID(); }

    public static boolean guestProfile(ServerPlayer player) {
        return WheelMenu.guestProfile(new Session(player, null));
    }

    static BoryaEntity selectForWindow(ServerPlayer player) {
        return WheelMenu.select(new Session(player, null));
    }

    public static BoryaEntity takeSelection(ServerPlayer player) {
        return WheelMenu.take(new Session(player, null));
    }

    public static boolean chooseFromWindow(ServerPlayer player, WheelPick choice) {
        return WheelMenu.fromWindow(new Session(player, null), choice);
    }

    public static List<WheelShow.Answer> answer(ServerPlayer player, BoryaEntity borya, BlockPos bed) {
        return WheelMenu.answers(new Session(player, bed), borya);
    }

    public static void opens2(ServerPlayer player, WheelAsk request) {
        WheelMenu.open(new Session(player, null), request);
    }

    public static boolean choice(ServerPlayer player, WheelPick choice) {
        return WheelMenu.choose(new Session(player, null), choice, nearest2(player));
    }

    static void inMine(ServerPlayer player, BoryaEntity borya, List<WheelShow.Answer> answers, String conduct, String wait) {
        WheelMenu.mine(new Session(player, null), borya, answers, conduct, wait);
    }

    static boolean assignHome(ServerPlayer player, BoryaEntity borya) {
        return WheelMenu.assignHome(new Session(player, null), borya);
    }

    public static boolean waitAnswer(BoryaEntity borya) {
        Request r2 = borya.firewood();
        if (r2 != null && !r2.question.isEmpty() && r2.answer.isEmpty() && r2.waitTo > 0L && borya.level().getGameTime() >= r2.waitTo) {
            r2.question = "";
            r2.waitTo = -1L;
        }
        return awaiting(borya, r2);
    }

    public static boolean canOrderMine(ServerPlayer player, BoryaEntity borya) {
        if (!borya.allowsControl(player) || !player.isAlive() || player.isSpectator() || player.level() != borya.level()) return false;
        return WheelMenu.ownsHome(borya, player.getUUID());
    }

    static boolean inMineBegan(ServerPlayer player, BoryaEntity borya, OwnMine.Goal goal) {
        prepareMine(borya, player.getUUID(), player.serverLevel(), goal);
        return true;
    }

    public static void prepareMine(BoryaEntity borya, UUID owner, ServerLevel level, OwnMine.Goal goal) {
        if (level == borya.level()) net.donila.friend.task.MinePrep.prepare(borya, owner, goal);
    }

    public static void inMineIWillGo(BoryaEntity borya, UUID whose, long now2, OwnMine.Goal goal) {
        WheelActions.inMineIWillGo(borya, whose, now2, goal);
    }

    static String early(BoryaEntity borya, int which) {
        return (!ON_PREP_WALL || firstMinuteOnPrepWall) && borya.level() instanceof ServerLevel world3 && world3.getGameTime() < 3600L ? signature(world3.getSeed(), which) : "";
    }

    static final class Session {
        final ServerPlayer player;
        final BlockPos position;
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos bed, target, table;
        final ServerLevel level;
        final UUID owner;
        final long now;
        final String orders = ASKED;
        ResourceLocation angry;

        Session(ServerPlayer player, BlockPos bed) {
            this.player = player;
            this.bed = bed;
            this.level = player.serverLevel();
            this.position = player.blockPosition();
            this.owner = player.getUUID();
            this.now = level.getGameTime();
        }

        BoryaEntity pointed() {
            var start = player.getEyePosition();
            var end = start.add(player.getViewVector(1.0F).scale(HAND));
            return level.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(HAND),
                b -> b.isAlive() && distanceSquared(b) <= HAND * HAND && player.hasLineOfSight(b)
                    && b.getBoundingBox().inflate(0.1).clip(start, end).isPresent()).stream()
                .min(Comparator.comparingDouble(this::distanceSquared)).orElse(null);
        }
        boolean visible(BoryaEntity who) { return player.hasLineOfSight(who); }
        static Session online(BoryaEntity who, UUID id) {
            ServerPlayer target = who.level().getServer().getPlayerList().getPlayer(id);
            return target == null ? null : new Session(target, null);
        }
        java.util.Map<UUID, String> players() {
            java.util.Map<UUID, String> current = new java.util.LinkedHashMap<>();
            for (ServerPlayer other : level.getServer().getPlayerList().getPlayers()) {
                if (!other.isSpectator()) current.put(other.getUUID(), other.getName().getString());
            }
            return current;
        }
        void tell(UUID target, String text) {
            ServerPlayer other = level.getServer().getPlayerList().getPlayer(target);
            if (other != null) other.displayClientMessage(Component.literal(net.donila.friend.talk.PlayerLanguage.tr(other, text)), false);
        }

        boolean day() { return level.isDay(); }
        boolean night() { return level.isNight(); }
        void stopped(BoryaEntity borya) { borya.bubble().say2("Ладно, дальше сам!"); }

        void look(long packed) {
            bed = Wheel.bed(player, packed);
            target(packed);
        }

        BoryaEntity find(UUID id) {
            Object entity = level.getEntity(id);
            return entity instanceof BoryaEntity ? (BoryaEntity)entity : null;
        }

        void target(long packed) { target = BlockPos.of(packed); }
        boolean sameWorld(BoryaEntity borya) { return level == borya.level(); }
        double distanceSquared(BoryaEntity borya) { return player.distanceToSqr(borya); }
        void nearby() { player.displayClientMessage(Component.translatable("mcfriend.order.nearby"), true); }
        void message(String text) { player.displayClientMessage(Component.literal(text), true); }
        boolean revive(BoryaEntity borya) { borya.startRevival(player); return true; }
        boolean torches() { return player.getInventory().countItem(net.minecraft.world.item.Items.TORCH) > 0; }
        String status(OwnMine mine) { return mine.status(); }
        boolean onSurface() { return WalkerEntity.choice(level, position); }
        HomeMemory.Home destination(BoryaEntity borya) { return LeadHome.homeTarget(borya); }
        boolean recovery(String id) { return RecoveryModule.isChoice(id); }
        boolean chooseRecovery(BoryaEntity borya, String id) { return RecoveryModule.choice(player, borya, id); }
        void recoveryOptions(BoryaEntity borya, List<WheelShow.Answer> options) { RecoveryModule.answers(player, borya, options); }
        boolean oreOffer(BoryaEntity borya) { return net.donila.friend.module.pingwheel.PingWheelModule.hasOreOffer(borya, player); }
        void answerOre(BoryaEntity borya, boolean yes) { net.donila.friend.module.pingwheel.PingWheelModule.answerOre(borya, player, yes); }

        boolean tableAt(int x, int y, int z) {
            BlockPos p = cursor.set(position.getX() + x, position.getY() + y, position.getZ() + z);
            if (!level.isLoaded(p) || !level.getBlockState(p).is(Blocks.CRAFTING_TABLE)) return false;
            table = p.immutable();
            return true;
        }
    }
}
