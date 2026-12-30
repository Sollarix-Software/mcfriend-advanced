package net.donila.friend.module.impostor;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ImpostorActor;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.platform.Platform;
import net.donila.friend.skills.FriendshipEvents;
import net.donila.friend.skills.WorldSkills;
import net.minecraft.util.math.BlockPos;
import net.minecraft.text.TranslatableText;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;

/** Native operations for the integrated server. No client classes here. */
abstract class ImpostorAccess {
    static final long NONE = Long.MIN_VALUE;
    final MinecraftServer server;
    ServerPlayerEntity player;
    BoryaEntity who;
    ImpostorActor actor;
    ImpostorAccess(MinecraftServer server) { this.server = server; }

    static boolean integrated(MinecraftServer server) {
        return !server.isDedicated() && server.isSinglePlayer();
    }

    boolean privateSession() {
        if (server.isRemote() || server.getPlayerManager().getPlayerList().size() != 1) return false;
        player = server.getPlayerManager().getPlayerList().get(0);
        return server.isHost(player.getGameProfile());
    }

    static void damaged(ServerPlayerEntity player) {
        player.sendMessage(new TranslatableText("mcfriend.impostor.damaged"), false);
    }

    static void interactions() {
        Platform.get().events().attackEntity((player, level, hand, entity, hit) ->
            !level.isClient && ImpostorModule.hit(player, entity) ? ActionResult.SUCCESS : ActionResult.PASS);
    }

    boolean bind(BoryaEntity borya, UUID original) {
        if (original != null && !original.equals(borya.getUuid())) return false;
        if (player == null || borya.getEntityWorld() != server.getOverworld() || !borya.permitsControl(player.getUuid())) return false;
        who = borya;
        return true;
    }

    boolean inOverworld() { return player.getEntityWorld() == server.getOverworld(); }
    boolean together() { return who.getEntityWorld() == player.getEntityWorld(); }
    boolean pulse() { return server.getTicks() % 20 == 0; }
    ServerWorld level() { return server.getOverworld(); }
    long day() { return level().getTimeOfDay(); }
    long here() { return player.getBlockPos().asLong(); }
    long actorPos() { return actor.getBlockPos().asLong(); }
    long boryaPos() { return who.getBlockPos().asLong(); }
    UUID identity() { return who.getUuid(); }
    int boryaId() { return who.getEntityId(); }
    double dx() { return player.getX(); }
    double dy() { return player.getY(); }
    double dz() { return player.getZ(); }
    double distance() { return who.distanceTo(player); }
    boolean underground() { return !level().isSkyVisible(player.getBlockPos()); }
    boolean crouching() { return who.isSneaking(); }
    boolean present() { return actor != null && !actor.removed && actor.isAlive(); }
    boolean fallen() { return actor != null && actor.getHealth() <= 0; }

    void clear() {
        if (actor != null) actor.remove();
        actor = null;
    }

    boolean safe(long cell) {
        BlockPos at = BlockPos.fromLong(cell);
        return level().isChunkLoaded(at) && level().getWorldBorder().contains(at)
            && level().getBlockState(at.down()).isSideSolidFullSquare(level(), at.down(), net.minecraft.util.math.Direction.UP)
            && level().isAir(at) && level().isAir(at.up());
    }

    boolean safeAboveBed(long cell) {
        BlockPos at = BlockPos.fromLong(cell);
        return level().isAir(at) && level().isAir(at.up());
    }

    boolean glass(long cell) {
        BlockPos at = BlockPos.fromLong(cell);
        if (!level().isChunkLoaded(at)) return false;
        return level().getBlockState(at).getBlock() == Blocks.GLASS || level().getBlockState(at).getBlock() == Blocks.GLASS_PANE;
    }

    boolean bed(long cell) {
        BlockPos at = BlockPos.fromLong(cell);
        return level().isChunkLoaded(at) && level().getBlockState(at).getBlock() instanceof BedBlock;
    }

    static long pack(int x, int y, int z) { return new BlockPos(x, y, z).asLong(); }
    static int bx(long cell) { return BlockPos.fromLong(cell).getX(); }
    static int by(long cell) { return BlockPos.fromLong(cell).getY(); }
    static int bz(long cell) { return BlockPos.fromLong(cell).getZ(); }

    void spawn(ImpostorStory s, long cell) {
        actor = new ImpostorActor(ModEntities.IMPOSTOR, level());
        actor.setUuid(s.actor);
        actor.updatePosition(bx(cell) + 0.5, by(cell), bz(cell) + 0.5);
        actor.setInvulnerable(!s.companion());
        actor.setHealth(s.companion() ? s.health : 20);
        rename(s);
        if (!level().spawnEntity(actor)) actor = null;
    }

    void rename(ImpostorStory s) {
        if (present()) actor.setCustomName(s.companion() ? translation("name." + s.name) : who.getName());
    }

    void move(long cell) { actor.sendTo(BlockPos.fromLong(cell)); }
    void sendOriginal(long cell) { who.sendTo(BlockPos.fromLong(cell)); }
    void swing() { actor.swingHand(Hand.MAIN_HAND); }
    void lie() { actor.setPose(net.minecraft.entity.EntityPose.SLEEPING); }
    void look() { actor.getLookControl().lookAt(player, 90F, 60F); }
    void crouch(boolean on) { actor.setSneaking(on); }

    double gaze() {
        return player.getRotationVec(1.0F).dotProduct(actor.getCameraPosVec(1.0F).subtract(player.getCameraPosVec(1.0F)).normalize());
    }

    boolean visible() { return actor.canSee(player); }

    void noise() {
        level().playSound(null, player.getBlockPos().add(-3, 0, 3), SoundEvents.BLOCK_WOODEN_DOOR_OPEN, SoundCategory.AMBIENT, 0.7F, 0.65F);
    }

    TranslatableText translation(String key, Object... args) { return new TranslatableText("mcfriend.impostor." + key, args); }
    void message(String key, Object... args) { player.sendMessage(translation(key, args), false); }
    String memory() {
        return player.getMainHandStack().isEmpty() ? translation("empty").getString() : player.getMainHandStack().getName().getString();
    }

    void reward() {
        try (WorldSkills.Scope scope = WorldSkills.activate(who)) {
            FriendshipEvents.addXp(who, player, 60, "impostor", 0);
        }
    }

    HostileEntity threat(double range) {
        return level().getEntitiesByClass(HostileEntity.class, player.getBoundingBox().expand(range),
            enemy -> enemy.isAlive() && enemy.getTarget() == player).stream()
            .min(java.util.Comparator.comparingDouble(enemy -> enemy.distanceTo(player))).orElse(null);
    }

    void fight(int power) {
        HostileEntity enemy = threat(12);
        if (enemy == null) return;
        if (actor.distanceTo(enemy) > 2.8) move(enemy.getBlockPos().asLong());
        else if (actor.canSee(enemy)) {
            swing();
            enemy.damage(net.minecraft.entity.damage.DamageSource.mob(actor), power);
        }
    }
}
