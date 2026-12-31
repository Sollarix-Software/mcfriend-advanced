package net.donila.friend.talk;

import java.util.UUID;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.Vec3d;

public final class Bubble extends SpeechDisplay {
    private final MobEntity who;
    private final TrackedData<NbtCompound> KEY;

    public NbtList historySnapshot() {
        return snapshot().value().getList("SpeechHistory", 10).copy();
    }

    public NbtList historyFor(UUID viewer) {
        return snapshotFor(viewer).value().getList("SpeechHistory", 10).copy();
    }

    public void readHistory(NbtCompound nbt) {
        restore(new CompanionTag(nbt));
    }

    public Bubble(MobEntity who, TrackedData<NbtCompound> key) {
        super(who instanceof BoryaEntity ? (BoryaEntity) who : null, true);
        this.who = who;
        this.KEY = key;
    }

    public static NbtCompound began() {
        return emptySpeech().value();
    }

    @Override long gameTime() { return who.getEntityWorld().getTime(); }
    @Override boolean clientSide() { return who.getEntityWorld().isClient; }

    public void notFar(Object whose, Vec3d point, double block) {
        limitDistance(whose, () -> who.getPos().distanceTo(point), block);
    }

    @Override String customName() { return who.hasCustomName() ? who.getName().getString() : null; }
    @Override void publish(CompanionTag bundle) { who.getDataTracker().set(KEY, bundle.value()); }
    @Override CompanionTag tracker() { return new CompanionTag(who.getDataTracker().get(KEY)); }

    @Override void sendPrivate(UUID ownerId, CompanionTag bundle) {
        if (!(who.getEntityWorld() instanceof net.minecraft.server.world.ServerWorld)) return;
        net.minecraft.server.world.ServerWorld level = (net.minecraft.server.world.ServerWorld)who.getEntityWorld();
        net.minecraft.server.network.ServerPlayerEntity owner = level.getServer().getPlayerManager().getPlayer(ownerId);
        net.donila.friend.platform.Platform platform = net.donila.friend.platform.Platform.get();
        if (owner != null && owner.getEntityWorld() == level && platform.canSend(owner, PrivateSpeech.TYPE)) {
            platform.sendToPlayer(owner, new PrivateSpeech(who.getEntityId(), bundle.value()));
        }
    }

    public void acceptPrivateSpeech(NbtCompound bundle) {
        receivePrivate(new CompanionTag(bundle));
    }

    public void numbers2(TrackedData<?> key) {
        if (this.KEY.equals(key)) {
            this.takesApart();
        }
    }

    public boolean visibleTo(net.minecraft.entity.player.PlayerEntity player) {
        return !(this.who instanceof BoryaEntity) || ((BoryaEntity)this.who).allowsControl(player)
            || this.who.getDataTracker().get(this.KEY).getBoolean("social");
    }
}
