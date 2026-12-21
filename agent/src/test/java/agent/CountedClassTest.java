package agent;

import agent.fixture.Halves;
import agent.fixture.Wide;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class CountedClassTest {

    @Test
    void countsEntriesIntoStaticMethod() {
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        final Probed probed = new Probed(Halves.class, visitor -> new CountedClass(visitor, Tally.entries()));
        probed.applyAsLong(count);
        MatcherAssert.assertThat(
            "does not count the entries into a static method",
            Tally.entries().snapshot().rows(),
            Matchers.hasItem(String.format("%s,half,(J)J,%d", probed.caller(), count))
        );
    }

    @Test
    void countsEntriesIntoConstructor() {
        final Probed probed = new Probed(Halves.class, visitor -> new CountedClass(visitor, Tally.entries()));
        probed.applyAsLong(ThreadLocalRandom.current().nextLong(5, 50));
        MatcherAssert.assertThat(
            "does not count the entry into a constructor",
            Tally.entries().snapshot().rows(),
            Matchers.hasItem(String.format("%s,<init>,()V,1", probed.caller()))
        );
    }

    @Test
    void keepsResultsOfCountedMethods() {
        final long count = ThreadLocalRandom.current().nextLong(5, 50);
        MatcherAssert.assertThat(
            "does not return the same result from a counted method",
            new Probed(Wide.class, visitor -> new CountedClass(visitor, Tally.entries())).applyAsLong(count),
            Matchers.equalTo(new Wide().applyAsLong(count))
        );
    }
}
