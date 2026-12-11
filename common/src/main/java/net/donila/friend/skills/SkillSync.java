package net.donila.friend.skills;

import net.donila.friend.platform.Platform;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class SkillSync {
    private static int tick2;
    private static CompoundTag послано;
    private static volatile boolean грязноКлиент;
    private static int клиентТиков;
    private static CompoundTag последнийСнимок;

    private SkillSync() {}

    public static void register() {
        Platform.get().network().s2c(SkillSnapshot.TYPE, SkillSnapshot.CODEC);
        Platform.get().network().c2s(SkillEdit.TYPE, SkillEdit.CODEC);

        Platform.get().network().onServer(SkillEdit.TYPE, (p, context) ->
                context.server().execute(() -> {
                    merge(p.data(), context.server().registryAccess());
                    разослать(context.server(), true);
                }));

        Platform.get().events().playerJoin((player, server) -> отправить(player, server));
        Platform.get().events().serverTickEnd(server -> {
            if (++tick2 % 20 == 0) разослать(server, false);
        });
        Platform.get().events().serverStopped(server -> послано = null);
    }

    private static CompoundTag snapshot(MinecraftServer with) {
        return WorldSkills.get().save(new CompoundTag(), with.registryAccess());
    }

    private static void отправить(ServerPlayer player, MinecraftServer with) {
        if (Platform.get().canSend(player, SkillSnapshot.TYPE)) {
            Platform.get().sendToPlayer(player, new SkillSnapshot(snapshot(with)));
        }
    }

    static void разослать(MinecraftServer with, boolean форс) {
        CompoundTag tr = snapshot(with);
        if (!форс && tr.equals(послано)) return;
        послано = tr;
        for (ServerPlayer player : with.getPlayerList().getPlayers()) {
            if (Platform.get().canSend(player, SkillSnapshot.TYPE)) {
                Platform.get().sendToPlayer(player, new SkillSnapshot(tr));
            }
        }
    }

    static void merge(CompoundTag data, HolderLookup.Provider r2) {
        WorldSkills toward = WorldSkills.load(data, r2);
        WorldSkills with = WorldSkills.get();
        with.opens2 = toward.opens2;
        with.pointsFear = Math.min(with.pointsFear, toward.pointsFear);
        with.pointsMine = Math.min(with.pointsMine, toward.pointsMine);
        with.pointsBoryaTake = Math.max(with.pointsBoryaTake, toward.pointsBoryaTake);
        with.pointsBoryaShow = Math.max(with.pointsBoryaShow, toward.pointsBoryaShow);
        with.wallShow = toward.wallShow;
        with.nodeShow = toward.nodeShow;
        with.tierFearShow = toward.tierFearShow;
        with.tierBoryaShow = toward.tierBoryaShow;
        with.wallMineShow = toward.wallMineShow;
        with.nodeMineShow = toward.nodeMineShow;
        with.tierMineShow = toward.tierMineShow;
        with.lockFearBroke |= toward.lockFearBroke;
        with.pickaxeMineShow |= toward.pickaxeMineShow;
        with.inPlaceInMine = Math.max(with.inPlaceInMine, toward.inPlaceInMine);
        with.oreLearns = toward.oreLearns;
        with.firstCoal |= toward.firstCoal;
        with.firstIron |= toward.firstIron;
        with.firstLapis |= toward.firstLapis;
        with.firstOre = toward.firstOre;
        with.firstDigWait = toward.firstDigWait;
        if (toward.tierGardenShow != null) {
            with.tierGardenShow = toward.tierGardenShow;
        }
        if (toward.tierHerdShow != null) {
            with.tierHerdShow = toward.tierHerdShow;
        }
        with.changed();
    }

    public static void accepted2(CompoundTag data, HolderLookup.Provider r2) {
        // В одиночной игре клиент и сервер делят одну JVM и один WorldSkills: подменять нечего.
        if (!WorldSkills.клиентУдалённого()) return;
        WorldSkills OLD = WorldSkills.get();
        WorldSkills n2 = WorldSkills.load(data, r2);
        n2.windowMineOpensMs = OLD.windowMineOpensMs;
        n2.returnWiggle = OLD.returnWiggle;
        n2.firstDigWaitSms = OLD.firstDigWaitSms;
        WorldSkills.подменить(n2);
        последнийСнимок = data;
        грязноКлиент = false;
    }

    public static void forgets() {
        if (WorldSkills.клиентУдалённого()) WorldSkills.сбросКлиента();
        последнийСнимок = null;
        грязноКлиент = false;
    }

    static void клиентИзменил() {
        грязноКлиент = true;
    }

    public static boolean пораСлать() {
        if (!грязноКлиент) return false;
        if (++клиентТиков < 5) return false;
        клиентТиков = 0;
        return Platform.get().canSendToServer(SkillEdit.TYPE);
    }

    public static void слатьСнимок(HolderLookup.Provider r2) {
        грязноКлиент = false;
        CompoundTag tr = WorldSkills.get().save(new CompoundTag(), r2);
        if (tr.equals(последнийСнимок)) return;
        последнийСнимок = tr;
        Platform.get().sendToServer(new SkillEdit(tr));
    }
}
