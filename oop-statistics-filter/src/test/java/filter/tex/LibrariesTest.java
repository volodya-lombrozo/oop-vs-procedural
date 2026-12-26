package filter.tex;

import java.io.StringReader;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class LibrariesTest {

    @Test
    void refusesRecordShorterThanHeader() {
        final double share = ThreadLocalRandom.current().nextDouble(0, 50);
        MatcherAssert.assertThat(
            "does not name the record, the library and the cells of a record shorter than the header",
            Assertions.assertThrows(
                IllegalStateException.class,
                () -> new Libraries(
                    () -> new StringReader(
                        String.format(
                            Locale.ROOT,
                            "Application,\"Static Public Methods, %%\",\"Constructors, %%\"%nŹdź 3.1,%.4f%n",
                            share
                        )
                    )
                ).iterator()
            ).getMessage(),
            Matchers.equalTo(
                "Record 1 of the libraries CSV, which starts with 'Źdź 3.1', holds 2 cells, not the 3 columns of its header"
            )
        );
    }

    @Test
    void refusesRecordLongerThanHeader() {
        final long total = ThreadLocalRandom.current().nextLong(1, 1_000_000L);
        MatcherAssert.assertThat(
            "does not name the cells of a record longer than the header",
            Assertions.assertThrows(
                IllegalStateException.class,
                () -> new Libraries(
                    () -> new StringReader(
                        String.format(Locale.ROOT, "Application,Total%nĞöl 0.4,%d,%d%n", total, total / 3)
                    )
                ).iterator()
            ).getMessage(),
            Matchers.containsString("holds 3 cells, not the 2 columns")
        );
    }

    @Test
    void refusesShortRecordOfLaterRun() {
        final long first = ThreadLocalRandom.current().nextLong(1, 1_000_000L);
        final long second = ThreadLocalRandom.current().nextLong(1, 1_000_000L);
        MatcherAssert.assertThat(
            "does not name the number of a short record that follows consistent ones",
            Assertions.assertThrows(
                IllegalStateException.class,
                () -> new Libraries(
                    () -> new StringReader(
                        String.format(
                            Locale.ROOT,
                            "Application,Total,Static Public Methods%nÆble 5.2,%d,%d%nÆble 5.2,%d,%d%nÆble 5.2,%d%n",
                            first,
                            first / 2,
                            second,
                            second / 2,
                            second
                        )
                    )
                ).iterator()
            ).getMessage(),
            Matchers.startsWith("Record 3 of the libraries CSV")
        );
    }

    @Test
    void refusesShortRecordBeforeShares() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Libraries(
                () -> new StringReader(
                    "Application,\"Static Public Methods, %\",\"Constructors, %\"\nÞorn 1.2,40,60\nÞorn 1.2,35\n"
                )
            ).iterator().next().shares(),
            "does not refuse a run that lacks a share column before it averages the shares"
        );
    }
}
