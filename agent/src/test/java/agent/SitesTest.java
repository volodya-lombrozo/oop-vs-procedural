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
            sites.rows(),
            Matchers.contains("0,static,a.B,c()V,d.E,f,()V,,,,,1")
        );
    }

    @Test
    void skipsSitesThatNeverRan() {
        final Sites sites = new Sites();
        sites.add("new,a.B,c()V,d.E,,", "");
        MatcherAssert.assertThat(
            "does not skip a site that never ran",
            sites.rows(),
            Matchers.emptyIterable()
        );
    }
}
