package agent;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Supplier;

/**
 * The calls that the receivers of one class made at one call site, with the number of
 * distinct receivers among them, up to a bound, and the number of calls whose receiver
 * had already reached the site, which together tell an object that the site reuses from
 * objects that are fresh at every call.
 * It knows a receiver by its identity hash code and keeps the codes in an open-addressed
 * table twice as large as the bound, so that every lookup ends soon at an empty slot.
 * Once the table holds as many codes as the bound, a receiver that it does not hold counts
 * neither as an instance nor as a reuse: a row whose instances equal the bound means that
 * many or more, and its reuses then count only the calls on the receivers that the table
 * holds, which is zero for receivers that are fresh at every call.
 * Two receivers with one identity hash code count as one.
 * A reset does not stop the calls that race with it, so a code that a thread inserts
 * while the reset clears the table may stay there uncounted, and the next window may
 * then report a few instances fewer than it saw, just as its calls may keep or lose
 * the few that raced with the reset.
 * A call counts itself among the calls before it reserves a slot or counts a reuse, and
 * a call that loses a slot to another thread gives its reservation back before it counts
 * a reuse, so a snapshot reads the reuses first, the instances next and the calls last:
 * then no call counts twice, and outside a reset the instances and the reuses of a row
 * never add up to more than its calls, even while calls race with the snapshot.
 */
final class Receiver {

    private final LongAdder calls;

    private final LongAdder reuses;

    private final AtomicLongArray slots;

    private final AtomicInteger size;

    Receiver() {
        this(64);
    }

    Receiver(final int bound) {
        this.calls = new LongAdder();
        this.reuses = new LongAdder();
        this.slots = new AtomicLongArray(bound * 2);
        this.size = new AtomicInteger();
    }

    void count(final int identity) {
        this.calls.increment();
        final long key = (long) identity << 1 | 1L;
        final int length = this.slots.length();
        int idx = Math.floorMod(identity, length);
        for (int probe = 0; probe < length; ++probe) {
            final long slot = this.slots.get(idx);
            if (slot == key) {
                this.reuses.increment();
                break;
            }
            if (slot == 0L) {
                if (!this.reserve()) {
                    break;
                }
                if (this.slots.compareAndSet(idx, 0L, key)) {
                    break;
                }
                this.size.decrementAndGet();
            } else {
                idx = (idx + 1) % length;
            }
        }
    }

    void reset() {
        this.calls.reset();
        this.reuses.reset();
        for (int idx = 0; idx < this.slots.length(); ++idx) {
            this.slots.set(idx, 0L);
        }
        this.size.set(0);
    }

    List<Supplier<String>> snapshot(final Supplier<String> head) {
        final long reused = this.reuses.sum();
        final int instances = this.size.get();
        final long sum = this.calls.sum();
        return sum > 0
            ? List.of(() -> String.format("%s,%d,%d,%d", head.get(), instances, reused, sum))
            : List.of();
    }

    private boolean reserve() {
        final int bound = this.slots.length() / 2;
        int now = this.size.get();
        while (now < bound && !this.size.compareAndSet(now, now + 1)) {
            now = this.size.get();
        }
        return now < bound;
    }
}
