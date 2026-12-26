package filter.selection;

import java.time.Duration;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class RetriedTest {

    @Test
    void readsTextAfterTransientFailures() {
        final AtomicInteger calls = new AtomicInteger();
        MatcherAssert.assertThat(
            "does not read the text after the origin fails twice",
            new Retried(
                () -> {
                    if (calls.incrementAndGet() < 3) {
                        throw new IllegalStateException("The page answers with the status 503");
                    }
                    return "## Ŧesting\n* [Ŝpock](https://ŝ.example)\n";
                },
                3,
                Duration.ofMillis(1)
            ).text(),
            Matchers.equalTo("## Ŧesting\n* [Ŝpock](https://ŝ.example)\n")
        );
    }

    @Test
    void readsOriginNoMoreThanAttemptsAllow() {
        final AtomicInteger calls = new AtomicInteger();
        MatcherAssert.assertThat(
            "does not stop reading the origin after the attempts run out",
            Assertions.assertThrows(
                IllegalStateException.class,
                new Retried(
                    () -> {
                        throw new IllegalStateException(
                            String.format("The page answers with the status 502 on call %d", calls.incrementAndGet())
                        );
                    },
                    4,
                    Duration.ofMillis(1)
                )::text
            ).getMessage(),
            Matchers.equalTo("The page answers with the status 502 on call 4")
        );
    }

    @Test
    void rethrowsLastFailureOfOrigin() {
        final AtomicInteger calls = new AtomicInteger();
        MatcherAssert.assertThat(
            "does not rethrow the last failure of the origin",
            Assertions.assertThrows(
                IllegalStateException.class,
                new Retried(
                    () -> {
                        throw new IllegalStateException(
                            Arrays.asList(
                                "The page answers with the status 503",
                                "The page answers with the status 429",
                                "The page answers with the status 504"
                            ).get(calls.getAndIncrement())
                        );
                    },
                    3,
                    Duration.ofMillis(1)
                )::text
            ).getMessage(),
            Matchers.equalTo("The page answers with the status 504")
        );
    }
}
