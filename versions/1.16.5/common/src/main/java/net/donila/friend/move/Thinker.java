/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.move;

import java.util.Set;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Router;
import net.donila.friend.move.Snapshot;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Thinker extends RouteWorker {
    private final BlockPos from;

    private Thinker(Router.Search search, Snapshot world, BlockPos from, int chunks, double cap, boolean aiming) {
        super(search, world, chunks, cap, aiming);
        this.from = from;
    }

    public BlockPos from() {
        return from;
    }

    public static Thinker start(World level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming) {
        return Thinker.start(level, from, goal, body, cap, aiming, Set.of());
    }

    public static Thinker start(World level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming, Set<BlockPos> sticky) {
        return Thinker.start(level, from, goal, body, cap, aiming, sticky, Set.of());
    }

    public static Thinker start(World level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming, Set<BlockPos> sticky, Set<Router.Leap> banned) {
        return Thinker.start(level, from, goal, body, cap, aiming, sticky, banned, Set.of(), Set.of());
    }

    public static Thinker start(World level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming, Set<BlockPos> sticky, Set<Router.Leap> banned, Set<BlockPos> gone, Set<BlockPos> put) {
        return Thinker.start(level, from, goal, body, cap, aiming, sticky, banned, gone, put, Set.of());
    }

    public static Thinker start(World level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming, Set<BlockPos> sticky, Set<Router.Leap> banned, Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry) {
        Snapshot world = Snapshot.around(level, from, SNAPSHOT_RADIUS);
        Router.Search search = Router.begin(world, from, goal, body);
        search.configure(sticky, banned, gone, put, dry, aiming);
        Thinker thinker = new Thinker(search, world, from, world.size(), cap, aiming);
        thinker.job.submit();
        return thinker;
    }
}
