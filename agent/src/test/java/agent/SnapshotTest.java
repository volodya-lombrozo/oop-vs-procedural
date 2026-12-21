package agent;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class SnapshotTest {

    @Test
    void formatsRowsOnlyWhenAsked() {
        final AtomicLong count = new AtomicLong(ThreadLocalRandom.current().nextLong(5, 50));
        final Snapshot snapshot = new Snapshot(List.of(() -> String.format("p,%d", count.get())));
        final long later = count.addAndGet(ThreadLocalRandom.current().nextLong(1, 9));
        MatcherAssert.assertThat(
            "does not wait until its rows are asked for to format them",
            snapshot.rows(),
            Matchers.contains(String.format("p,%d", later))
        );
    }
}
