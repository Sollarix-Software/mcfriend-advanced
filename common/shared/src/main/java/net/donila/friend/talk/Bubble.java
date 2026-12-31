package net.donila.friend.talk;

import net.donila.friend.platform.NbtCompat;

import java.util.UUID;
import net.donila.friend.platform.CompanionTag;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public final class Bubble extends SpeechDisplay {
    private final Mob who;
    private final EntityDataAccessor<CompoundTag> KEY;

    public ListTag historySnapshot() {
        return NbtCompat.list(snapshot().value(), "SpeechHistory", 10).copy();
    }

    public ListTag historyFor(UUID viewer) {
        return NbtCompat.list(snapshotFor(viewer).value(), "SpeechHistory", 10).copy();
    }

    public void readHistory(CompoundTag nbt) {
        restore(new CompanionTag(nbt));
    }

    public Bubble(Mob who, EntityDataAccessor<CompoundTag> key) {
        super(who instanceof BoryaEntity ? (BoryaEntity) who : null, false);
        this.who = who;
        this.KEY = key;
    }

    public static CompoundTag began() {
        return emptySpeech().value();
    }

    @Override long gameTime() { return who.level().getGameTime(); }
    @Override boolean clientSide() { return who.level().isClientSide; }

    public void notFar(Object whose, Vec3 point, double block) {
        limitDistance(whose, () -> who.position().distanceTo(point), block);
    }

    @Override String customName() { return who.hasCustomName() ? who.getName().getString() : null; }
    @Override void publish(CompanionTag bundle) { who.getEntityData().set(KEY, bundle.value()); }
    @Override CompanionTag tracker() { return new CompanionTag(who.getEntityData().get(KEY)); }

    @Override void sendPrivate(UUID ownerId, CompanionTag bundle) {
        if (!(who.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        var owner = level.getServer().getPlayerList().getPlayer(ownerId);
        if (owner != null && owner.level() == level && PrivateSpeech.supported(owner)) {
            net.donila.friend.platform.Platform.get().sendToPlayer(owner, new PrivateSpeech(who.getId(), bundle.value()));
        }
    }

    public void acceptPrivateSpeech(CompoundTag bundle) {
        receivePrivate(new CompanionTag(bundle));
    }

    public void numbers2(EntityDataAccessor<?> key) {
        if (this.KEY.equals(key)) {
            this.takesApart();
        }
    }

    public void numbers(List<DataValue<?>> list2) {
        for (DataValue<?> ch : list2) {
            if (ch.id() == net.donila.friend.platform.GameCompat.dataId(this.KEY)) {
                this.takesApart();
                return;
            }
        }
    }

    public boolean visibleTo(net.minecraft.world.entity.player.Player player) {
        return !(this.who instanceof BoryaEntity borya)
            || borya.allowsControl(player)
            || this.who.getEntityData().get(this.KEY).getBoolean("social");
    }
}
