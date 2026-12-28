package net.donila.friend.client.okno;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.okno.BoryaWindowBeings;
import net.donila.friend.okno.BoryaWindowBeings.Being;
import net.donila.friend.platform.ClientOnly;

/** Keep private copies off the client world. Real entities always take precedence when already loaded. */
@ClientOnly
abstract class WindowCast<E> {
    final Map<Integer, E> COPIES = new HashMap<>();
    private final ArrayDeque<BoryaWindowBeings> waiting = new ArrayDeque<>();
    private List<Being> last = java.util.Collections.emptyList();

    abstract boolean ready();
    abstract boolean available();
    abstract E local(int number);
    abstract boolean matches(E entity, Being with);
    abstract E create(Being with);
    abstract void store(Being with, E copies);
    abstract void update(E copies, Being with, boolean firstFrame);
    abstract void hold(E copies);

    final void queue(BoryaWindowBeings packet) {
        waiting.add(packet);
        while (waiting.size() > 3) waiting.poll();
    }

    final void advance() {
        BoryaWindowBeings packet = waiting.poll();
        if (packet == null) {
            for (E entity : COPIES.values()) hold(entity);
            return;
        }
        if (!ready()) return;
        Set<Integer> exists = new HashSet<>();
        for (Being with : packet.who2()) {
            exists.add(with.number());
            E entity = COPIES.get(with.number());
            boolean fresh = entity == null || !matches(entity, with);
            if (fresh) {
                entity = create(with);
                if (entity == null) {
                    COPIES.remove(with.number());
                    continue;
                }
                store(with, entity);
            }
            update(entity, with, fresh);
        }
        COPIES.keySet().retainAll(exists);
        last = packet.who2();
    }

    final List<E> visible() {
        List<E> visible = new ArrayList<>();
        if (!available()) return visible;
        for (Being with : last) {
            E itself = local(with.number());
            if (itself == null || !matches(itself, with)) itself = COPIES.get(with.number());
            if (itself != null) visible.add(itself);
        }
        return visible;
    }

    final void clear() {
        waiting.clear();
        BoryaWindowScreen.forgetsDoll();
        COPIES.clear();
        last = java.util.Collections.emptyList();
    }
}
