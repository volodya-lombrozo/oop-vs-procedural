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
}
