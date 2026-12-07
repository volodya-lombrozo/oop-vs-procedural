package filter.workload;

import filter.CSV;
import java.io.StringReader;
import java.util.Arrays;
import java.util.Collections;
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
                    "class,method,descriptor,calls\na.B,c,()V,1\na.B,d,(I)V,8\nä.Ö,ü,()J,2\n"
                )
            ).methods(),
            Matchers.equalTo(3L)
        );
    }

    @Test
    void averagesMethodsOverRuns() {
        MatcherAssert.assertThat(
            "does not average the methods listed in every run",
            new Profile(
                Arrays.<CSV>asList(
                    () -> new StringReader("class,method,descriptor,calls\na.B,c,()V,1\na.B,d,(I)V,8\n"),
                    () -> new StringReader(
                        "class,method,descriptor,calls\na.B,c,()V,1\na.B,d,(I)V,8\na.B,e,()V,3\na.B,f,()V,5\n"
                    )
                )
            ).methods(),
            Matchers.equalTo(3L)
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
                        "class,method,descriptor,calls\nx.Y,act,(Lx/Request;J)V,7\nx.Y,act,(Lx/Request;)V,%d\n",
                        calls
                    )
                )
            ).calls("x.Y.act(Lx/Request;)V"),
            Matchers.equalTo(calls)
        );
    }

    @Test
    void averagesCallsOfHandlerOverRuns() {
        final long first = 2L * (new Random().nextInt(50_000) + 1);
        final long second = 2L * (new Random().nextInt(50_000) + 1);
        MatcherAssert.assertThat(
            "does not average the calls of the handler over the runs",
            new Profile(
                Arrays.<CSV>asList(
                    () -> new StringReader(String.format("class,method,descriptor,calls\nń.M,go,()V,%d\n", first)),
                    () -> new StringReader(String.format("class,method,descriptor,calls\nń.M,go,()V,%d\n", second))
                )
            ).calls("ń.M.go()V"),
            Matchers.equalTo((first + second) / 2)
        );
    }

    @Test
    void rejectsAbsentHandler() {
        final Profile profile = new Profile(
            () -> new StringReader("class,method,descriptor,calls\nq.W,e,()V,4\n")
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> profile.calls("q.W.r()V"),
            "does not reject a handler that the profile does not list"
        );
    }

    @Test
    void rejectsHandlerMissingFromOneRun() {
        final Profile profile = new Profile(
            Arrays.<CSV>asList(
                () -> new StringReader("class,method,descriptor,calls\nq.W,e,()V,4\n"),
                () -> new StringReader("class,method,descriptor,calls\nq.W,r,()V,9\n")
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> profile.calls("q.W.e()V"),
            "does not reject a handler that one of the runs does not list"
        );
    }

    @Test
    void sumsCallsOfRepeatedMethod() {
        MatcherAssert.assertThat(
            "does not sum the calls of a method that two class loaders loaded",
            new Profile(
                () -> new StringReader("class,method,descriptor,calls\nŕ.T,y,()V,6\nŕ.T,y,()V,35\n")
            ).counts().get("ŕ.T.y()V"),
            Matchers.equalTo(41L)
        );
    }

    @Test
    void averagesCountsOverRuns() {
        MatcherAssert.assertThat(
            "does not average the calls of a method over the runs",
            new Profile(
                Arrays.<CSV>asList(
                    () -> new StringReader("class,method,descriptor,calls\nś.U,z,(I)I,10\n"),
                    () -> new StringReader("class,method,descriptor,calls\nś.U,z,(I)I,30\n")
                )
            ).counts().get("ś.U.z(I)I"),
            Matchers.equalTo(20L)
        );
    }

    @Test
    void rejectsProfileWithoutRuns() {
        final Profile profile = new Profile(Collections.<CSV>emptyList());
        Assertions.assertThrows(
            IllegalStateException.class,
            profile::counts,
            "does not reject a profile that has no runs"
        );
    }
}
