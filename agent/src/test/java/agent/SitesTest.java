package agent;

import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class SitesTest {

    @Test
    void countsOnlyCallsAfterReset() {
        final Sites sites = new Sites();
        final int site = sites.add("static,a.B,c()V,d.E,f,()V", "f()V");
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        for (long idx = 0; idx < count; ++idx) {
            sites.site(site).count();
        }
        sites.reset();
        sites.site(site).count();
        MatcherAssert.assertThat(
            "does not forget the calls made before a reset",
            sites.snapshot().rows(),
            Matchers.contains("0,static,a.B,c()V,d.E,f,()V,,,,,1")
        );
    }

    @Test
    void keepsCountsFrozenAtSnapshot() {
        final Sites sites = new Sites();
        final int site = sites.add("virtual,g.H,i()V,j.K,l,()V", "l()V");
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        for (long idx = 0; idx < count; ++idx) {
            sites.site(site).count();
        }
        final Snapshot snapshot = sites.snapshot();
        sites.site(site).count();
        MatcherAssert.assertThat(
            "does not keep the counts frozen at the snapshot, while the program calls on",
            snapshot.rows(),
            Matchers.contains(String.format("0,virtual,g.H,i()V,j.K,l,()V,,,,,%d", count))
        );
    }

    @Test
    void keepsReceiverCountsFrozenAtSnapshot() {
        final Sites sites = new Sites();
        final int site = sites.add("interface,m.N,o()V,java.lang.Runnable,run,()V", "run()V");
        final Runnable receiver = () -> { };
        final int identity = System.identityHashCode(receiver);
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        for (long idx = 0; idx < count; ++idx) {
            sites.site(site).count(receiver.getClass(), identity);
        }
        final Snapshot snapshot = sites.snapshot();
        sites.site(site).count(receiver.getClass(), identity);
        MatcherAssert.assertThat(
            "does not keep the receiver counts frozen at the snapshot, while the program calls on",
            snapshot.rows(),
            Matchers.contains(Matchers.endsWith(String.format(",1,%d,%d", count - 1, count)))
        );
    }

    @Test
    void skipsSitesThatNeverRan() {
        final Sites sites = new Sites();
        sites.add("new,a.B,c()V,d.E,,", "");
        MatcherAssert.assertThat(
            "does not skip a site that never ran",
            sites.snapshot().rows(),
            Matchers.emptyIterable()
        );
    }
}
