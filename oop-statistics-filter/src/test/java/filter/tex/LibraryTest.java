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
            ).iterator().next().share("Static", 2),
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
            ).iterator().next().count("Static", 2),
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
            ).iterator().next().low("Static", 2),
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
        MatcherAssert.assertThat(
            "does not name the library and the column of the most calls that the CSV lacks",
            Assertions.assertThrows(
                IllegalStateException.class,
                () -> new Libraries(
                    () -> new StringReader("Application,Total,Not Found Methods\nŃ 0.6,12,5\n")
                ).iterator().next().peak("Stray Methods")
            ).getMessage(),
            Matchers.equalTo("The library 'Ń 0.6' has no count column 'Stray Methods'")
        );
    }

    @Test
    void rejectsPeakOfColumnThatRunLacks() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader("Application,Total,Stray Methods\nǦ 2.9,31,4\nǦ 2.9,28\n")
            ).iterator().next().peak("Stray Methods"),
            "does not reject the most calls of a column that one run of the library lacks"
        );
    }

    @Test
    void rejectsCountOfPrefixThatNoColumnHas() {
        MatcherAssert.assertThat(
            "does not name the library and the prefix of a count that no column of the CSV holds",
            Assertions.assertThrows(
                IllegalStateException.class,
                () -> new Libraries(
                    () -> new StringReader("Application,Total,Synthetic Methods\nŐz 7.3,12,5\n")
                ).iterator().next().count("Not Found")
            ).getMessage(),
            Matchers.equalTo("The library 'Őz 7.3' has no count column that starts with 'Not Found'")
        );
    }

    @Test
    void rejectsCountOfPrefixThatOnlyShareColumnHas() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader("Application,Calls,\"Megamorphic Calls, %\"\nÛ 1.8,640,3.5\n")
            ).iterator().next().count("Megamorphic Calls"),
            "does not reject a count whose prefix only a share column has"
        );
    }

    @Test
    void rejectsCountOfPrefixThatRunLacks() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader("Application,Total,Distinct Methods\nȘ 4.4,77,19\nȘ 4.4,81\n")
            ).iterator().next().count("Distinct Methods"),
            "does not reject a count whose column one run of the library lacks"
        );
    }

    @Test
    void rejectsShareOfPrefixThatNoColumnHas() {
        MatcherAssert.assertThat(
            "does not name the library and the prefix of a share that no column of the CSV holds",
            Assertions.assertThrows(
                IllegalStateException.class,
                () -> new Libraries(
                    () -> new StringReader("Application,\"Static Calls, %\"\nÇa 0.2,41.5\n")
                ).iterator().next().share("Megamorphic Calls")
            ).getMessage(),
            Matchers.equalTo("The library 'Ça 0.2' has no share column that starts with 'Megamorphic Calls'")
        );
    }

    @Test
    void rejectsShareOfPrefixThatOnlyCountColumnHas() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader("Application,Unresolved Calls,\"Static Methods, %\"\nĦ 5.1,93,8.25\n")
            ).iterator().next().share("Unresolved"),
            "does not reject a share whose prefix only a count column has"
        );
    }

    @Test
    void rejectsShareOfPrefixThatRunLacks() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "Application,Total,\"Static Calls, %%\"%nĐ 6.7,53,%.4f%nĐ 6.7,49%n",
                        ThreadLocalRandom.current().nextDouble(0, 100)
                    )
                )
            ).iterator().next().share("Static Calls"),
            "does not reject a share whose column one run of the library lacks"
        );
    }

    @Test
    void rejectsLowestShareOfPrefixThatNoColumnHas() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader("Application,\"Instance Public Methods, %\"\nŒ 3.3,61.5\nŒ 3.3,58.25\n")
            ).iterator().next().low("Static"),
            "does not reject the lowest share of a prefix that no column of the CSV has"
        );
    }

    @Test
    void rejectsHighestShareOfPrefixThatNoColumnHas() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader("Application,\"Constructors, %\"\nÞ 8.6,7.75\nÞ 8.6,9.5\n")
            ).iterator().next().high("Synthetic"),
            "does not reject the highest share of a prefix that no column of the CSV has"
        );
    }

    @Test
    void rejectsShareOverFewerColumnsThanReaderExpects() {
        MatcherAssert.assertThat(
            "does not name the library, the prefix, and the columns of a share that lost one of them",
            Assertions.assertThrows(
                IllegalStateException.class,
                () -> new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Private Methods, %\",\"Public Static Methods, %\"\nĂ 1,1.5,40.25\n"
                    )
                ).iterator().next().share("Static", 2)
            ).getMessage(),
            Matchers.equalTo(
                "The library 'Ă 1' has 1 share columns that start with 'Static', not 2: [Static Private Methods]"
            )
        );
    }

    @Test
    void rejectsShareOverMoreColumnsThanReaderExpects() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader(
                    "Application,\"Static Private Methods, %\",\"Static Public Methods, %\",\"Static Hidden Methods, %\"\nŢ 9,2.5,30,0.75\n"
                )
            ).iterator().next().share("Static", 2),
            "does not reject a share over more columns than its reader expects"
        );
    }

    @Test
    void rejectsShareOfPrefixThatSeveralColumnsHave() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "Application,\"Instance Private Methods, %%\",\"Instance Public Methods, %%\"%nŮ 4,%.4f,%.4f%n",
                        ThreadLocalRandom.current().nextDouble(0, 50),
                        ThreadLocalRandom.current().nextDouble(0, 50)
                    )
                )
            ).iterator().next().share("Instance"),
            "does not reject a share of one column whose prefix several columns have"
        );
    }

    @Test
    void rejectsCountOverFewerColumnsThanReaderExpects() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader(
                    "Application,Instance Private Methods,Instance Public Methods,Protected Instance Methods\nŇ 2,7,31,4\n"
                )
            ).iterator().next().count("Instance", 3),
            "does not reject a count over fewer columns than its reader expects"
        );
    }

    @Test
    void rejectsCountOfPrefixThatSeveralColumnsHave() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader("Application,Static Private Methods,Static Public Methods\nŔ 6,19,83\n")
            ).iterator().next().count("Static"),
            "does not reject a count of one column whose prefix several columns have"
        );
    }

    @Test
    void rejectsHighestShareOverFewerColumnsThanReaderExpects() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader(
                    "Application,\"Instance Public Methods, %\",\"Instance Private Methods, %\"\nĽ 5,61.5,3\nĽ 5,70,1.25\n"
                )
            ).iterator().next().high("Instance", 4),
            "does not reject the highest share over fewer columns than its reader expects"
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
