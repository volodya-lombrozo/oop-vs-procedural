package filter.tex;

import java.io.StringReader;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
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
}
