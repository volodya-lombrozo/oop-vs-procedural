package agent;

import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class ReceiverTest {

    @Test
    void countsReusedInstanceOnce() {
        final Receiver receiver = new Receiver(ThreadLocalRandom.current().nextInt(4, 32));
        final int identity = ThreadLocalRandom.current().nextInt();
        final int count = ThreadLocalRandom.current().nextInt(5, 50);
        for (int idx = 0; idx < count; ++idx) {
            receiver.count(identity);
        }
        MatcherAssert.assertThat(
            "does not count the calls on one reused instance as one instance and its reuses",
            receiver.rows(() -> "x"),
            Matchers.contains(String.format("x,1,%d,%d", count - 1, count))
        );
    }

    @Test
    void countsEveryFreshInstance() {
        final int count = ThreadLocalRandom.current().nextInt(5, 50);
        final Receiver receiver = new Receiver(count + ThreadLocalRandom.current().nextInt(1, 9));
        ThreadLocalRandom.current().ints().distinct().limit(count).forEach(receiver::count);
        MatcherAssert.assertThat(
            "does not count every fresh instance as an instance of its own",
            receiver.rows(() -> "y"),
            Matchers.contains(String.format("y,%d,0,%d", count, count))
        );
    }

    @Test
    void stopsCountingInstancesAtBound() {
        final int bound = ThreadLocalRandom.current().nextInt(4, 32);
        final int count = bound + ThreadLocalRandom.current().nextInt(1, 99);
        final Receiver receiver = new Receiver(bound);
        ThreadLocalRandom.current().ints().distinct().limit(count).forEach(receiver::count);
        MatcherAssert.assertThat(
            "does not stop counting fresh instances at its bound",
            receiver.rows(() -> "z"),
            Matchers.contains(String.format("z,%d,0,%d", bound, count))
        );
    }

    @Test
    void countsReusesOfPoolLargerThanBound() {
        final int bound = ThreadLocalRandom.current().nextInt(4, 32);
        final int[] pool = ThreadLocalRandom.current().ints().distinct().limit(bound + 1L).toArray();
        final int rounds = ThreadLocalRandom.current().nextInt(2, 9);
        final Receiver receiver = new Receiver(bound);
        for (int round = 0; round < rounds; ++round) {
            for (final int identity : pool) {
                receiver.count(identity);
            }
        }
        MatcherAssert.assertThat(
            "does not tell a pool of reused instances beyond its bound from fresh instances",
            receiver.rows(() -> "w"),
            Matchers.contains(String.format("w,%d,%d,%d", bound, bound * (rounds - 1), rounds * (bound + 1)))
        );
    }

    @Test
    void forgetsInstancesOnReset() {
        final Receiver receiver = new Receiver(ThreadLocalRandom.current().nextInt(4, 32));
        final int identity = ThreadLocalRandom.current().nextInt();
        receiver.count(identity);
        receiver.reset();
        receiver.count(identity);
        MatcherAssert.assertThat(
            "does not forget the instances that it saw before a reset",
            receiver.rows(() -> "v"),
            Matchers.contains("v,1,0,1")
        );
    }

    @Test
    void skipsHeadOfReceiverThatNeverCalled() {
        MatcherAssert.assertThat(
            "does not skip the head of a receiver class that made no call",
            new Receiver(ThreadLocalRandom.current().nextInt(4, 32)).rows(
                () -> {
                    throw new IllegalStateException("The head of a silent receiver is resolved");
                }
            ),
            Matchers.emptyIterable()
        );
    }

    @Test
    void skipsReceiverThatNeverCalled() {
        MatcherAssert.assertThat(
            "does not skip a receiver class that made no call",
            new Receiver(ThreadLocalRandom.current().nextInt(4, 32)).rows(() -> "u"),
            Matchers.emptyIterable()
        );
    }
}
