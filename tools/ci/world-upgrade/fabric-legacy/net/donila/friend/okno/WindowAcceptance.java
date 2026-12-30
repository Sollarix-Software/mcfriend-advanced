package net.donila.friend.okno;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.net.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

public final class WindowAcceptance {
    private static ServerPlayerEntity viewer(ServerWorld world) {
        return new ServerPlayerEntity(world.getServer(), world,
                new GameProfile(UUID.randomUUID(), "Viewer"), new ServerPlayerInteractionManager(world));
    }

    public static void check(ServerWorld world) {
        var who = BoryaWindowServer.whose(world.getPlayers().get(0));
        var a = viewer(world);
        var b = viewer(world);
        var manager = world.getPlayers().get(0).getUuid();
        if (!net.donila.friend.entity.SharedAccess.claim(who, manager)
                || !net.donila.friend.entity.SharedAccess.update(who, manager, "trust", a.getUuid(), "ViewerA")
                || !net.donila.friend.entity.SharedAccess.update(who, manager, "trust", b.getUuid(), "ViewerB")) {
            throw new IllegalStateException("shared viewer roles unavailable");
        }
        var first = new BoryaWindow(1, a.inventory, who);
        var second = new BoryaWindow(2, b.inventory, who);
        a.currentScreenHandler = first;
        b.currentScreenHandler = second;
        // NearbyScene sorts the mutable entity list returned by the world.
        var scene = new BoryaWindowBeings.Scene(new ArrayList<>(List.of(who)), who);
        var hidden = new WorldAroundBorya.Sent();
        hidden.saw22 = new WorldAroundBorya.Seen(0, 0, 0, 1, 1);
        if (scene.visibleTo(first.sent).who2().size() != 1 || !scene.visibleTo(hidden).who2().isEmpty()
                || scene.visibleTo(second.sent).who2().size() != 1)
            throw new IllegalStateException("visibility leaked between viewers");
        var viewers = List.of(a, b);
        List<CustomPayload> left = new ArrayList<>(), right = new ArrayList<>();
        for (int tick = 1; tick <= 20; tick++) {
            BoryaWindowServer.tick(tick, viewers, (player, packet) -> (player == a ? left : right).add(packet));
        }
        var frames = left.stream().filter(p -> !(p instanceof BoryaWindowWorld)).toList();
        var other = right.stream().filter(p -> !(p instanceof BoryaWindowWorld)).toList();
        if (frames.size() != 10 || other.size() != 10 || left.size() <= 10 || right.size() <= 10)
            throw new IllegalStateException("window packet counts " + left.size() + "/" + right.size());
        for (int i = 0; i < frames.size(); ++i)
            if (frames.get(i) != other.get(i)) throw new IllegalStateException("duplicate scan");
        int chunks = first.sent.snapshot.size();
        if (chunks == 0 || second.sent.snapshot.isEmpty()) throw new IllegalStateException("empty snapshot");
        // A section built after the packet hit its size limit has no entry in piece2.
        first.sent.snapshot.put(Long.MAX_VALUE, first.sent.snapshot.values().iterator().next());
        BoryaWindowServer.tick(25, viewers, (player, packet) -> {});
        if (first.sent.snapshot.containsKey(Long.MAX_VALUE))
            throw new IllegalStateException("stale unsent section");
        first.close(a);
        a.currentScreenHandler = a.playerScreenHandler;
        if (!first.sent.snapshot.isEmpty() || first.sent.saw22 != null || second.sent.snapshot.isEmpty())
            throw new IllegalStateException("viewer cache not isolated");
        BoryaWindowServer.tick(30, viewers, (player, packet) -> {
            if (player == a) throw new IllegalStateException("closed window");
        });
        var remote = viewer(world.getServer().getWorld(World.NETHER));
        remote.currentScreenHandler = new BoryaWindow(3, remote.inventory, who);
        BoryaWindowServer.tick(30, List.of(remote), (player, packet) -> {
            throw new IllegalStateException("cross-dimension window");
        });
        a.currentScreenHandler = new BoryaWindow(4, a.inventory, who);
        List<CustomPayload> reopened = new ArrayList<>();
        BoryaWindowServer.tick(35, List.of(a), (player, packet) -> reopened.add(packet));
        if (reopened.stream().noneMatch(p -> p instanceof BoryaWindowWorld))
            throw new IllegalStateException("no new terrain after reopen");
        a.currentScreenHandler.close(a);
        second.close(b);
        System.out.println("CI_LEGACY_WINDOW_OK packets=" + left.size() + "/" + right.size()
                + " cachedSections=" + chunks + " closed=0");
    }
}
