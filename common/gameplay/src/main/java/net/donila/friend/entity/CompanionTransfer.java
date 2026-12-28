package net.donila.friend.entity;
import net.donila.friend.McFriend;
import net.donila.friend.home.HomeMemory;

/** Only an entity restored from a save can return from an unsupported dimension. */
abstract class CompanionTransfer<P> {
    abstract String dimension();
    abstract P spawn();
    abstract P block(HomeMemory.Home home);
    abstract int x(P pos);
    abstract int y(P pos);
    abstract int z(P pos);
    abstract boolean loaded(int chunkX, int chunkZ);
    abstract int surface(int x, int z);
    abstract String describe(P pos);
    abstract void move(double x, double y, double z);

    static boolean permitted(boolean overworld, java.util.function.Supplier<String> name) {
        if (overworld) return true;
        McFriend.LOGGER.info("Боря: в {} меня не перенести — порталы и переносы в другой мир на меня не работают", name.get());
        return false;
    }

    final boolean recover(BoryaEntity who) {
        if (!who.fromWritten) {
            McFriend.LOGGER.info("Боря: появиться в {} не могу — только в обычном мире", dimension());
            CompanionWorld.discard(who);
            return true;
        }
        HomeMemory.Home home = who.home().home();
        P destination = home != null ? block(home) : spawn();
        int x = x(destination), z = z(destination);
        int y = home == null && loaded(x >> 4, z >> 4) ? surface(x, z) : y(destination);
        McFriend.LOGGER.info("Боря: я в {} — назад в обычный мир, {}", dimension(), describe(destination));
        move(x + 0.5, y, z + 0.5);
        return true;
    }
}
