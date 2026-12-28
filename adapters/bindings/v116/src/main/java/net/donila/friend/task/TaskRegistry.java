package net.donila.friend.task;

import java.util.List;

/** Compatibility entry point for callers that supply their own building tasks. */
public final class TaskRegistry {
    private TaskRegistry() {}

    public static List<Task> all() {
        return TaskRoster.legacy();
    }
}
