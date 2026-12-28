package net.donila.friend.mind;

import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import net.donila.friend.McFriend;
import net.donila.friend.settings.Secrets;

public class Mind {
    public record Reply(UUID recipient, String text) {}

    private final Queue<Reply> ready = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean thinking = new AtomicBoolean(false);

    public boolean isThinking() {
        return this.thinking.get();
    }

    public boolean ask(String playerName, String memory, String situation) {
        return this.ask(playerName, memory, situation, false);
    }

    public boolean ask(String playerName, String memory, String situation, boolean english) {
        return askFor(null, playerName, memory, situation, english);
    }

    public boolean askFor(UUID recipient, String playerName, String memory, String situation) {
        return askFor(recipient, playerName, memory, situation, false);
    }

    public boolean askFor(UUID recipient, String playerName, String memory, String situation, boolean english) {
        Settings settings = Settings.get();
        if (!this.thinking.compareAndSet(false, true)) {
            return false;
        }
        if (!this.ready.isEmpty()) {
            this.thinking.set(false);
            return false;
        }

        String system = Prompt.system(playerName, memory, english);
        Transcript.rememberSystem(system);
        long started = System.currentTimeMillis();
        CompletableFuture<String> request;
        try {
            request = Llm.ask(settings.forRequest(), system, situation);
        } catch (RejectedExecutionException e) {
            this.thinking.set(false);
            return false;
        }

        request.whenComplete((answer, error) -> {
            try {
                long millis = System.currentTimeMillis() - started;
                if (error != null) {
                    String why = rootMessage(error);
                    McFriend.LOGGER.warn("Мозг молчит: {}", why);
                    Transcript.add(situation, why, millis, true);
                } else if (answer != null && !answer.trim().isEmpty()) {
                    this.ready.add(new Reply(recipient, answer));
                    Transcript.add(situation, answer, millis, false);
                }
            } finally {
                this.thinking.set(false);
            }
        });
        return true;
    }

    public String take() {
        Reply reply = takeReply();
        return reply == null ? null : reply.text();
    }

    public Reply takeReply() {
        return this.ready.poll();
    }

    private static String rootMessage(Throwable e) {
        Throwable t = e;

        while (t.getCause() != null) {
            t = t.getCause();
        }

        return Secrets.redact(t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
    }
}
