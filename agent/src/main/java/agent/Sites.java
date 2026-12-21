package agent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * All call sites and allocation sites that the agent has probed, each found by the number
 * that its probe passes, so that a probe reaches its counters without a lookup by name.
 */
final class Sites {

    private final Object lock;

    private volatile Site[] all;

    Sites() {
        this.lock = new Object();
        this.all = new Site[0];
    }

    int add(final String head, final String method) {
        synchronized (this.lock) {
            final Site[] grown = Arrays.copyOf(this.all, this.all.length + 1);
            grown[this.all.length] = new Site(head, method);
            this.all = grown;
            return grown.length - 1;
        }
    }

    Site site(final int number) {
        return this.all[number];
    }

    void reset() {
        for (final Site site : this.all) {
            site.reset();
        }
    }

    Snapshot snapshot() {
        final Site[] sites = this.all;
        final List<Supplier<String>> rows = new ArrayList<>(sites.length);
        for (int idx = 0; idx < sites.length; ++idx) {
            rows.addAll(sites[idx].snapshot(idx));
        }
        return new Snapshot(rows);
    }
}
