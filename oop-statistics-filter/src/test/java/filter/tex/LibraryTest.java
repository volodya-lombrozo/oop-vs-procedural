package filter.tex;

import java.io.StringReader;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class LibraryTest {

    @Test
    void sumsSharesOfColumnsWithPrefix() {
        final double priv = ThreadLocalRandom.current().nextDouble(0, 50);
        final double pub = ThreadLocalRandom.current().nextDouble(0, 50);
        MatcherAssert.assertThat(
            "does not sum the shares of all static columns",
            new Libraries(
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "Application,\"Static Private Methods, %%\",Static Public Methods,\"Static Public Methods, %%\",\"Constructors, %%\"%nЖук 1.0,%.4f,999,%.4f,7.5%n",
                        priv,
                        pub
                    )
                )
            ).iterator().next().share("Static"),
            Matchers.closeTo(priv + pub, 0.001)
        );
    }

    @Test
    void sumsCountsOfColumnsWithPrefix() {
        final long priv = ThreadLocalRandom.current().nextLong(0, 100_000);
        final long pub = ThreadLocalRandom.current().nextLong(0, 100_000);
        MatcherAssert.assertThat(
            "does not sum the counts of all static columns",
            new Libraries(
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "Application,Static Private Methods,\"Static Private Methods, %%\",Static Public Methods,Constructors%nЖук 1.0,%d,12.5,%d,31%n",
                        priv,
                        pub
                    )
                )
            ).iterator().next().count("Static"),
            Matchers.equalTo(priv + pub)
        );
    }

    @Test
    void readsTotalCalls() {
        final long total = ThreadLocalRandom.current().nextLong(1, 1_000_000_000L);
        MatcherAssert.assertThat(
            "does not read the total number of calls",
            new Libraries(
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "Application,Total,Static Public Methods%nЁж 2.3,%d,7%n",
                        total
                    )
                )
            ).iterator().next().calls(),
            Matchers.equalTo(total)
        );
    }

    @Test
    void averagesSharesOverRuns() {
        final double first = ThreadLocalRandom.current().nextDouble(0, 50);
        final double second = ThreadLocalRandom.current().nextDouble(0, 50);
        MatcherAssert.assertThat(
            "does not average the static share over the runs of a library",
            new Libraries(
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "Application,\"Static Public Methods, %%\"%nŁoś 4.1,%.4f%nŁoś 4.1,%.4f%n",
                        first,
                        second
                    )
                )
            ).iterator().next().share("Static"),
            Matchers.closeTo((first + second) / 2, 0.001)
        );
    }

    @Test
    void findsLowestShareOverRuns() {
        MatcherAssert.assertThat(
            "does not find the lowest static share over the runs of a library",
            new Libraries(
                () -> new StringReader(
                    "Application,\"Static Public Methods, %\",\"Static Private Methods, %\"\nŁoś 4.1,12.5,1.5\nŁoś 4.1,3.25,7\nŁoś 4.1,20,0\n"
                )
            ).iterator().next().low("Static"),
            Matchers.closeTo(10.25, 0.001)
        );
    }

    @Test
    void findsHighestShareOverRuns() {
        MatcherAssert.assertThat(
            "does not find the highest instance share over the runs of a library",
            new Libraries(
                () -> new StringReader(
                    "Application,\"Instance Public Methods, %\"\nŻubr 0.9,61.5\nŻubr 0.9,77.25\nŻubr 0.9,70\n"
                )
            ).iterator().next().high("Instance"),
            Matchers.closeTo(77.25, 0.001)
        );
    }

    @Test
    void averagesCallsOverRuns() {
        final long first = 2 * ThreadLocalRandom.current().nextLong(1, 500_000_000L);
        final long second = 2 * ThreadLocalRandom.current().nextLong(1, 500_000_000L);
        MatcherAssert.assertThat(
            "does not average the total number of calls over the runs",
            new Libraries(
                () -> new StringReader(
                    String.format(Locale.ROOT, "Application,Total%nĘ 1,%d%nĘ 1,%d%n", first, second)
                )
            ).iterator().next().calls(),
            Matchers.equalTo((first + second) / 2)
        );
    }

    @Test
    void findsMostCallsOfColumnOverRuns() {
        final long most = ThreadLocalRandom.current().nextLong(1000, 1_000_000L);
        MatcherAssert.assertThat(
            "does not find the most calls of a column over the runs of a library",
            new Libraries(
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "Application,Total,Stray Methods,Stray Fields%nĆma 3.1,9,%d,7%nĆma 3.1,8,%d,5000000%nĆma 3.1,7,%d,3%n",
                        most - ThreadLocalRandom.current().nextLong(1, 1000),
                        most,
                        most - ThreadLocalRandom.current().nextLong(1, 1000)
                    )
                )
            ).iterator().next().peak("Stray Methods"),
            Matchers.equalTo(most)
        );
    }

    @Test
    void rejectsPeakOfColumnThatCsvLacks() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new Libraries(
                () -> new StringReader("Application,Total,Not Found Methods\nŃ 0.6,12,5\n")
            ).iterator().next().peak("Stray Methods"),
            "does not reject the most calls of a column that the CSV lacks"
        );
    }

    @Test
    void groupsRunsOfEachLibrary() {
        MatcherAssert.assertThat(
            "does not group the rows of each library into one library",
            new Libraries(
                () -> new StringReader("Application,Total\nŚ 1,5\nŚ 1,7\nŹ 2,9\nŹ 2,3\nŹ 2,1\n")
            ),
            Matchers.iterableWithSize(2)
        );
    }

    @Test
    void countsRunsOfLibrary() {
        MatcherAssert.assertThat(
            "does not count the runs of a library",
            new Libraries(
                () -> new StringReader("Application,Total\nŃ 3,5\nŃ 3,7\nŃ 3,9\n")
            ).iterator().next().runs(),
            Matchers.equalTo(3)
        );
    }
}
