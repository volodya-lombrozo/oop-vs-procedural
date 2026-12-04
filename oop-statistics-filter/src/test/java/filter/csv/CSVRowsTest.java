package filter.csv;

import java.io.StringReader;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class CSVRowsTest {

    @Test
    void keepsRowsOfEveryGivenPackage() {
        MatcherAssert.assertThat(
            "does not keep the calls of the second package of a library",
            new CSVRows(
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "\"Method\",\"Time (ms)\",\"Avg. Time (ms)\",\"Own Time (ms)\",\"Count\"%n\"org.ёлка.Ветка.run() Ветка.java\",\"1\",\"1\",\"0\",\"%d\"%n\"com.шишка.Семя.grow(int) Семя.java\",\"2\",\"1\",\"0\",\"%d\"%n",
                        ThreadLocalRandom.current().nextInt(1, 10_000),
                        ThreadLocalRandom.current().nextInt(1, 10_000)
                    )
                ),
                new String[] {"org.ёлка", "com.шишка"}
            ).toSet(),
            Matchers.hasSize(2)
        );
    }
}
