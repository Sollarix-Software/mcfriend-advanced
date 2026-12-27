import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.donila.friend.move.RouteQueue;

class RouteQueueAcceptance {
    public static void main(String[] args) throws Exception {
        System.setProperty("mcfriend.thinkers", "1");
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        AtomicInteger cancelled = new AtomicInteger();
        AtomicInteger stale = new AtomicInteger();
        new RouteQueue.Job(() -> {
            started.countDown();
            try {
                finish.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        }, finish::countDown).submit();
        if (!started.await(5, TimeUnit.SECONDS)) throw new AssertionError("worker did not start");
        for (int i = 0; i < 100; i++) {
            var job = new RouteQueue.Job(stale::incrementAndGet, cancelled::incrementAndGet);
            job.submit();
            job.cancel();
        }
        for (int i = 0; i < 33; i++) {
            new RouteQueue.Job(stale::incrementAndGet, cancelled::incrementAndGet).submit();
        }
        if (cancelled.get() != 101) throw new AssertionError("queue bound");
        RouteQueue.clear();
        CountDownLatch fresh = new CountDownLatch(1);
        new RouteQueue.Job(fresh::countDown, () -> {}).submit();
        if (!fresh.await(5, TimeUnit.SECONDS) || stale.get() != 0 || cancelled.get() != 133) {
            throw new AssertionError("cancelled route ran or next server blocked");
        }
        System.out.println("CI_ROUTE_QUEUE_OK");
    }
}
