package net.donila.friend.module.impostor;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ImpostorActor;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.platform.Platform;
import net.donila.friend.skills.FriendshipEvents;
import net.donila.friend.skills.WorldSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;

/** Native operations for the integrated server. No client classes here. */
abstract class ImpostorAccess {
    static final long NONE = Long.MIN_VALUE;
    final MinecraftServer server;
    ServerPlayer player;
    BoryaEntity who;
    ImpostorActor actor;
    ImpostorAccess(MinecraftServer server) { this.server = server; }

    static boolean integrated(MinecraftServer server) {
        return !server.isDedicatedServer() && server.isSingleplayer();
    }

    boolean privateSession() {
        if (server.isPublished() || server.getPlayerList().getPlayers().size() != 1) return false;
        player = server.getPlayerList().getPlayers().get(0);
        return server.isSingleplayerOwner(player.getGameProfile());
    }

    static void damaged(ServerPlayer player) {
        player.sendSystemMessage(Component.translatable("mcfriend.impostor.damaged"));
    }

    static void interactions() {
        Platform.get().events().attackEntity((player, level, hand, entity, hit) ->
            !level.isClientSide && ImpostorModule.hit(player, entity) ? InteractionResult.SUCCESS : InteractionResult.PASS);
    }

    boolean bind(BoryaEntity borya, UUID original) {
        if (original != null && !original.equals(borya.getUUID())) return false;
        if (player == null || borya.level() != server.overworld() || !borya.permitsControl(player.getUUID())) return false;
        who = borya;
        return true;
    }

    boolean inOverworld() { return player.level() == server.overworld(); }
    boolean together() { return who.level() == player.level(); }
    boolean pulse() { return server.getTickCount() % 20 == 0; }
    ServerLevel level() { return server.overworld(); }
    long day() { return level().getDayTime(); }
    long here() { return player.blockPosition().asLong(); }
    long actorPos() { return actor.blockPosition().asLong(); }
    long boryaPos() { return who.blockPosition().asLong(); }
    UUID identity() { return who.getUUID(); }
    int boryaId() { return who.getId(); }
    double dx() { return player.getX(); }
    double dy() { return player.getY(); }
    double dz() { return player.getZ(); }
    double distance() { return who.distanceTo(player); }
    boolean underground() { return !level().canSeeSky(player.blockPosition()); }
    boolean crouching() { return who.isShiftKeyDown(); }
    boolean present() { return actor != null && !actor.isRemoved() && actor.isAlive(); }
    boolean fallen() { return actor != null && actor.getHealth() <= 0; }

    void clear() {
        if (actor != null) actor.discard();
        actor = null;
    }

    boolean safe(long cell) {
        BlockPos at = BlockPos.of(cell);
        return level().hasChunkAt(at) && level().getWorldBorder().isWithinBounds(at)
            && level().getBlockState(at.below()).isFaceSturdy(level(), at.below(), net.minecraft.core.Direction.UP)
            && level().isEmptyBlock(at) && level().isEmptyBlock(at.above());
    }

    boolean safeAboveBed(long cell) {
        BlockPos at = BlockPos.of(cell);
        return level().isEmptyBlock(at) && level().isEmptyBlock(at.above());
    }

    boolean glass(long cell) {
        BlockPos at = BlockPos.of(cell);
        if (!level().hasChunkAt(at)) return false;
        return level().getBlockState(at).getBlock() == Blocks.GLASS || level().getBlockState(at).getBlock() == Blocks.GLASS_PANE;
    }

    boolean bed(long cell) {
        BlockPos at = BlockPos.of(cell);
        return level().hasChunkAt(at) && level().getBlockState(at).getBlock() instanceof BedBlock;
    }

    static long pack(int x, int y, int z) { return new BlockPos(x, y, z).asLong(); }
    static int bx(long cell) { return BlockPos.of(cell).getX(); }
    static int by(long cell) { return BlockPos.of(cell).getY(); }
    static int bz(long cell) { return BlockPos.of(cell).getZ(); }

    void spawn(ImpostorStory s, long cell) {
        actor = new ImpostorActor(ModEntities.IMPOSTOR, level());
        actor.setUUID(s.actor);
        actor.setPos(bx(cell) + 0.5, by(cell), bz(cell) + 0.5);
        actor.setInvulnerable(!s.companion());
        actor.setHealth(s.companion() ? s.health : 20);
        rename(s);
        if (!level().addFreshEntity(actor)) actor = null;
    }

    void rename(ImpostorStory s) {
        if (present()) actor.setCustomName(s.companion() ? translation("name." + s.name) : who.getName());
    }

    void move(long cell) { actor.sendTo(BlockPos.of(cell)); }
    void sendOriginal(long cell) { who.sendTo(BlockPos.of(cell)); }
    void swing() { actor.swing(InteractionHand.MAIN_HAND); }
    void lie() { actor.setPose(net.minecraft.world.entity.Pose.SLEEPING); }
    void look() { actor.getLookControl().setLookAt(player, 90F, 60F); }
    void crouch(boolean on) { actor.setShiftKeyDown(on); }

    double gaze() {
        return player.getLookAngle().dot(actor.getEyePosition().subtract(player.getEyePosition()).normalize());
    }

    boolean visible() { return actor.hasLineOfSight(player); }

    void noise() {
        level().playSound(null, player.blockPosition().offset(-3, 0, 3), SoundEvents.WOODEN_DOOR_OPEN, SoundSource.AMBIENT, 0.7F, 0.65F);
    }

    Component translation(String key, Object... args) { return Component.translatable("mcfriend.impostor." + key, args); }
    void message(String key, Object... args) { player.sendSystemMessage(translation(key, args)); }
    String memory() {
        return player.getMainHandItem().isEmpty() ? translation("empty").getString() : player.getMainHandItem().getHoverName().getString();
    }

    void reward() {
        try (WorldSkills.Scope scope = WorldSkills.activate(who)) {
            FriendshipEvents.addXp(who, player, 60, "impostor", 0);
        }
    }

    Monster threat(double range) {
        return level().getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(range),
            enemy -> enemy.isAlive() && enemy.getTarget() == player).stream()
            .min(java.util.Comparator.comparingDouble(enemy -> enemy.distanceTo(player))).orElse(null);
    }

    void fight(int power) {
        Monster enemy = threat(12);
        if (enemy == null) return;
        if (actor.distanceTo(enemy) > 2.8) move(enemy.blockPosition().asLong());
        else if (actor.hasLineOfSight(enemy)) {
            swing();
            enemy.hurt(actor.damageSources().mobAttack(actor), power);
        }
    }
}
