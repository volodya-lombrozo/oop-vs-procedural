package filter.workload;

import java.io.StringReader;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class ProfileTest {

    @Test
    void countsMethods() {
        MatcherAssert.assertThat(
            "does not count the methods listed in the profile",
            new Profile(
                () -> new StringReader(
                    "\"Method\",\"Time (ms)\",\"Count\"\n\"a.B.c() B.java\",\"3\",\"1\"\n\"a.B.d(int) B.java\",\"0\",\"8\"\n\"ä.Ö.ü() Ö.java\",\"1\",\"2\"\n"
                )
            ).methods(),
            Matchers.equalTo(3)
        );
    }

    @Test
    void countsCallsOfHandler() {
        final long calls = new Random().nextInt(100_000) + 1;
        MatcherAssert.assertThat(
            "does not count the calls of the handler",
            new Profile(
                () -> new StringReader(
                    String.format(
                        "\"Method\",\"Time (ms)\",\"Count\"\n\"x.Y.act(Request, Long) Y.java\",\"3\",\"7\"\n\"x.Y.act(Request) Y.java\",\"5\",\"%d\"\n",
                        calls
                    )
                )
            ).calls("x.Y.act(Request)"),
            Matchers.equalTo(calls)
        );
    }

    @Test
    void rejectsAbsentHandler() {
        final Profile profile = new Profile(
            () -> new StringReader("\"Method\",\"Time (ms)\",\"Count\"\n\"q.W.e() W.java\",\"1\",\"4\"\n")
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> profile.calls("q.W.r()"),
            "does not reject a handler that the profile does not list"
        );
    }

    @Test
    void sumsCallsOfRepeatedMethod() {
        MatcherAssert.assertThat(
            "does not sum the calls of a method that the profile lists twice",
            new Profile(
                () -> new StringReader(
                    "\"Method\",\"Count\"\n\"ŕ.T.y() T.java\",\"6\"\n\"ŕ.T.y() T.java\",\"35\"\n"
                )
            ).counts().get("ŕ.T.y() T.java"),
            Matchers.equalTo(41L)
        );
    }
}
