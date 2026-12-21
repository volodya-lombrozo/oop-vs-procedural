package agent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * All methods that the agent has counted, each found by the number that its probe passes,
 * so that a probe reaches its counter without a lookup by name.
 */
final class Entries {

    private final Object lock;

    private volatile Entry[] all;

    Entries() {
        this.lock = new Object();
        this.all = new Entry[0];
    }

    int add(final String head) {
        synchronized (this.lock) {
            final Entry[] grown = Arrays.copyOf(this.all, this.all.length + 1);
            grown[this.all.length] = new Entry(head);
            this.all = grown;
            return grown.length - 1;
        }
    }

    Entry entry(final int number) {
        return this.all[number];
    }

    void reset() {
        for (final Entry entry : this.all) {
            entry.reset();
        }
    }

    Snapshot snapshot() {
        final Entry[] entries = this.all;
        final List<Supplier<String>> rows = new ArrayList<>(entries.length);
        for (final Entry entry : entries) {
            rows.addAll(entry.snapshot());
        }
        return new Snapshot(rows);
    }
}
