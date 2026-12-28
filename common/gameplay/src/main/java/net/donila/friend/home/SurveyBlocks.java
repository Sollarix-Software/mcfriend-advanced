package net.donila.friend.home;
import net.donila.friend.home.HomeGuess.Clue;
import net.donila.friend.home.HomeGuess.Material;

/** Ordered, lazy probes: query a block entity only after recognizing a chest. */
abstract class SurveyBlocks<S, C, P> {
    abstract boolean door(S state);
    abstract boolean bed(S state);
    abstract boolean storage(S state);
    abstract boolean full(C chunk, P pos);
    abstract boolean furnace(S state);
    abstract boolean workplace(S state);
    abstract boolean lit(S state);
    abstract boolean window(S state);
    abstract boolean decoration(S state);
    abstract boolean solid(S state, C chunk, P pos);
    abstract boolean handy(S state);
    abstract boolean stone(S state);
    abstract boolean tree(S state);

    final int identify(S state, C chunk, P pos, int[] materials) {
        if (door(state)) return Clue.DOOR.bit();
        if (bed(state)) return Clue.BED.bit();
        if (storage(state)) return Clue.CHEST.bit() | (full(chunk, pos) ? Clue.THING.bit() : 0);
        if (furnace(state)) return Clue.FURNACE.bit();
        if (workplace(state)) return Clue.CRAFTING_TABLE.bit();
        if (lit(state)) return Clue.LIGHT_N.bit();
        if (window(state)) return Clue.WINDOW.bit();
        if (decoration(state)) return Clue.DECOR.bit();
        if (solid(state, chunk, pos)) materials[material(state).ordinal()]++;
        return 0;
    }

    final Material material(S state) {
        if (handy(state)) return Material.HANDY;
        if (stone(state)) return Material.STONE;
        return tree(state) ? Material.TREE : Material.PROCESSED;
    }

    final boolean furniture(S state) {
        return bed(state) || storage(state) || workplace(state) || decoration(state);
    }

    static boolean sleepHere(Zones.Zone zone, int x, int y, int z) {
        return y >= zone.lower() - 1 && y <= zone.top() && HomeGuess.nearby(zone, x + 0.5, z + 0.5, 1);
    }

    static boolean passable(boolean empty, double height, boolean supported) {
        return empty ? supported : step(height);
    }

    static boolean step(double height) { return height <= 0.5; }
}
