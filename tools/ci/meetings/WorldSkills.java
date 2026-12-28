package net.donila.friend.skills;

public final class WorldSkills {
    public static Object active;
    public static Scope activate(Object owner) {
        Object previous = active;
        active = owner;
        return () -> active = previous;
    }
    public interface Scope extends AutoCloseable {
        void close();
    }
}
