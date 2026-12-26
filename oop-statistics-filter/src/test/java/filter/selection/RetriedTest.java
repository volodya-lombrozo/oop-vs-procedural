package filter.selection;

import java.time.Duration;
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
        try {
            new Retried(
                () -> {
                    calls.incrementAndGet();
                    throw new IllegalStateException("The page answers with the status 502");
                },
                4,
                Duration.ofMillis(1)
            ).text();
        } catch (final IllegalStateException ex) {
        }
        MatcherAssert.assertThat(
            "does not stop reading the origin after the attempts run out",
            calls.get(),
            Matchers.equalTo(4)
        );
    }

    @Test
    void rethrowsLastFailureOfOrigin() {
        final Retried text = new Retried(
            () -> {
                throw new IllegalStateException("The page answers with the status 504");
            },
            2,
            Duration.ofMillis(1)
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            text::text,
            "does not fail when every attempt fails"
        );
    }
}
