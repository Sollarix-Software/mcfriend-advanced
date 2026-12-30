package net.donila.friend.module.recovery;

import net.donila.friend.platform.PacketProtocol;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.BoryaSkills;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class RecoveryNetwork {
    private static State state = new State(0, 0, 0, null);
    private static ResourceLocation markerDimension;
    private static long markerAt;

    private RecoveryNetwork() {}

    static void register() {
        Buy.KIND.c2s();
        State.KIND.s2c();
        Buy.KIND.onServer((buy, context) -> context.execute(() -> {
            String skill = BoryaSkills.fromBit(buy.mask);
            ServerPlayer player = context.player();
            if (skill != null && net.donila.friend.entity.Companions.connected(player)
                    && net.donila.friend.entity.SharedAccess.skills(context.server(), player.getUUID())) {
                try (var scope = net.donila.friend.skills.WorldSkills.activate(player)) {
                    RecoveryModule.buy(player, skill);
                }
                net.donila.friend.skills.SkillSync.afterPurchase(player);
            }
        }));
    }

    @ClientOnly
    public static void registerClient() {
        State.KIND.onClient((payload, context) -> context.execute(() -> {
            state = payload;
            var world = context.client().level;
            markerDimension = world == null ? null : world.dimension().location();
            markerAt = System.currentTimeMillis();
        }));
        Platform.get().client().playDisconnect((handler, client) -> {
            state = new State(0, 0, 0, null);
            markerDimension = null;
        });
    }

    static void sendState(ServerPlayer player, BlockPos marker) {
        if (!State.KIND.canSend(player)) return;
        try (var scope = net.donila.friend.skills.WorldSkills.activate(player)) {
            sendForOwner(player, marker);
        }
    }

    private static void sendForOwner(ServerPlayer player, BlockPos marker) {
        int learned = (BoryaSkills.learned(BoryaSkills.FIRST_AID) ? 1 : 0)
            | (BoryaSkills.learned(BoryaSkills.RETURN_ITEMS) ? 2 : 0);
        Platform.get().sendToPlayer(player, new State(RecoveryModule.availability(), learned, BoryaProgress.points(), marker));
    }

    @ClientOnly
    public static boolean available(String id) {
        return (state.availability & BoryaSkills.bit(id)) != 0;
    }

    /** Есть хотя бы один из Corpse, GraveStone, PlayerRevive — на клиенте или уже сообщённый сервером. */
    @ClientOnly
    public static boolean modsPresent() {
        Platform platform = Platform.get();
        return state.availability != 0
            || platform.isModLoaded("playerrevive")
            || platform.isModLoaded("gravestone")
            || platform.isModLoaded("corpse");
    }

    @ClientOnly
    public static boolean learned(String id) {
        return (state.learned & BoryaSkills.bit(id)) != 0;
    }

    @ClientOnly
    public static boolean buy(String id) {
        if (!available(id) || learned(id) || BoryaProgress.points() <= 0 || !Buy.KIND.canSendToServer()) return false;
        Platform.get().sendToServer(new Buy(BoryaSkills.bit(id)));
        return true;
    }

    @ClientOnly
    static BlockPos marker() {
        var world = Minecraft.getInstance().level;
        return world != null && world.dimension().location().equals(markerDimension)
            && System.currentTimeMillis() - markerAt < 3000 ? state.marker : null;
    }

    private record Buy(int mask) implements WirePacket {
        static final PacketKind<Buy> KIND = new PacketKind<>(Buy.class, McFriend.id(PacketProtocol.RECOVERY_BUY),
            (buf, buy) -> buf.writeByte(buy.mask), buf -> new Buy(buf.readUnsignedByte()));
        @Override public PacketKind<?> kind() { return KIND; }
    }

    private record State(int availability, int learned, int points, BlockPos marker) implements WirePacket {
        static final PacketKind<State> KIND = new PacketKind<>(State.class, McFriend.id("recovery_state"),
            (buf, state) -> {
                buf.writeByte(state.availability);
                buf.writeByte(state.learned);
                buf.writeVarInt(state.points);
                buf.writeBoolean(state.marker != null);
                if (state.marker != null) buf.writeBlockPos(state.marker);
            },
            buf -> new State(buf.readUnsignedByte(), buf.readUnsignedByte(), buf.readVarInt(),
                buf.readBoolean() ? buf.readBlockPos() : null));
        @Override public PacketKind<?> kind() { return KIND; }
    }
}
