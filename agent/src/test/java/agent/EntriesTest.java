package agent;

import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class EntriesTest {

    @Test
    void countsOnlyEntriesAfterReset() {
        final Entries entries = new Entries();
        final int method = entries.add("a.B,c,(I)V");
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        for (long idx = 0; idx < count; ++idx) {
            entries.entry(method).count();
        }
        entries.reset();
        entries.entry(method).count();
        MatcherAssert.assertThat(
            "does not forget the entries made before a reset",
            entries.snapshot().rows(),
            Matchers.contains("a.B,c,(I)V,1")
        );
    }

    @Test
    void keepsCountsFrozenAtSnapshot() {
        final Entries entries = new Entries();
        final int method = entries.add("g.H,i,(J)Z");
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        for (long idx = 0; idx < count; ++idx) {
            entries.entry(method).count();
        }
        final Snapshot snapshot = entries.snapshot();
        entries.entry(method).count();
        MatcherAssert.assertThat(
            "does not keep the entries frozen at the snapshot, while the program calls on",
            snapshot.rows(),
            Matchers.contains(String.format("g.H,i,(J)Z,%d", count))
        );
    }

    @Test
    void skipsMethodsThatNeverRan() {
        final Entries entries = new Entries();
        entries.add("d.E,f,()J");
        MatcherAssert.assertThat(
            "does not skip a method that never ran",
            entries.snapshot().rows(),
            Matchers.emptyIterable()
        );
    }
}
