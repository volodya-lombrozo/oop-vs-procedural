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
            new Snapshot(receiver.snapshot(() -> "x")).rows(),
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
            new Snapshot(receiver.snapshot(() -> "y")).rows(),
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
            new Snapshot(receiver.snapshot(() -> "z")).rows(),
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
            new Snapshot(receiver.snapshot(() -> "w")).rows(),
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
            new Snapshot(receiver.snapshot(() -> "v")).rows(),
            Matchers.contains("v,1,0,1")
        );
    }

    @Test
    void skipsHeadOfReceiverThatNeverCalled() {
        MatcherAssert.assertThat(
            "does not skip the head of a receiver class that made no call",
            new Snapshot(
                new Receiver(ThreadLocalRandom.current().nextInt(4, 32)).snapshot(
                    () -> {
                        throw new IllegalStateException("The head of a silent receiver is resolved");
                    }
                )
            ).rows(),
            Matchers.emptyIterable()
        );
    }

    @Test
    void keepsCountsThatItSawBeforeResolvingHead() {
        final Receiver receiver = new Receiver(ThreadLocalRandom.current().nextInt(4, 32));
        final int identity = ThreadLocalRandom.current().nextInt();
        final int count = ThreadLocalRandom.current().nextInt(5, 50);
        for (int idx = 0; idx < count; ++idx) {
            receiver.count(identity);
        }
        MatcherAssert.assertThat(
            "does not keep the counts it saw before the head resolved, while the program calls on",
            new Snapshot(
                receiver.snapshot(
                    () -> {
                        receiver.count(identity);
                        return "u";
                    }
                )
            ).rows(),
            Matchers.contains(String.format("u,1,%d,%d", count - 1, count))
        );
    }

    @Test
    void countsSharedInstancesOnceAcrossThreads() {
        final int threads = ThreadLocalRandom.current().nextInt(4, 9);
        final int[] codes = ThreadLocalRandom.current().ints().distinct().limit(ThreadLocalRandom.current().nextInt(8, 40)).toArray();
        final Receiver receiver = new Receiver(codes.length + threads + ThreadLocalRandom.current().nextInt(1, 9));
        new Crowd(threads, codes).accept(receiver);
        MatcherAssert.assertThat(
            "does not count the instances that several threads share once each, and their other calls as reuses",
            new Snapshot(receiver.snapshot(() -> "t")).rows(),
            Matchers.contains(
                String.format("t,%d,%d,%d", codes.length, codes.length * (threads - 1), codes.length * threads)
            )
        );
    }

    @Test
    void stopsCountingInstancesAtBoundAcrossThreads() {
        final int bound = ThreadLocalRandom.current().nextInt(4, 32);
        final Receiver receiver = new Receiver(bound);
        new Crowd(
            ThreadLocalRandom.current().nextInt(4, 9),
            ThreadLocalRandom.current().ints().distinct().limit(bound * 2L + ThreadLocalRandom.current().nextInt(1, 99)).toArray()
        ).accept(receiver);
        MatcherAssert.assertThat(
            "does not count exactly as many instances as its bound when several threads see more",
            new Snapshot(receiver.snapshot(() -> "s")).rows(),
            Matchers.contains(Matchers.startsWith(String.format("s,%d,", bound)))
        );
    }

    @Test
    void keepsInstancesAndReusesWithinCallsWhileOneThreadCalls() {
        MatcherAssert.assertThat(
            "does not keep the instances and reuses of a row within its calls while a thread calls on",
            new Race(
                1,
                ThreadLocalRandom.current().nextInt(20_000, 40_000),
                ThreadLocalRandom.current().ints().distinct().limit(ThreadLocalRandom.current().nextInt(1, 9)).toArray()
            ).apply(new Receiver(ThreadLocalRandom.current().nextInt(16, 32))).stream()
                .map(row -> row.split(","))
                .filter(cells -> Long.parseLong(cells[1]) + Long.parseLong(cells[2]) > Long.parseLong(cells[3]))
                .map(cells -> String.join(",", cells))
                .toList(),
            Matchers.emptyIterable()
        );
    }

    @Test
    void keepsInstancesAndReusesWithinCallsWhileThreadsInsertTogether() {
        final int threads = ThreadLocalRandom.current().nextInt(4, 9);
        final int[] codes = ThreadLocalRandom.current().ints().distinct().limit(ThreadLocalRandom.current().nextInt(20_000, 40_000)).toArray();
        MatcherAssert.assertThat(
            "does not keep the instances and reuses of a row within its calls while threads insert the same codes",
            new Race(threads, 1, codes).apply(new Receiver(codes.length + threads)).stream()
                .map(row -> row.split(","))
                .filter(cells -> Long.parseLong(cells[1]) + Long.parseLong(cells[2]) > Long.parseLong(cells[3]))
                .map(cells -> String.join(",", cells))
                .toList(),
            Matchers.emptyIterable()
        );
    }
}
