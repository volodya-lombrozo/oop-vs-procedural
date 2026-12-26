package filter.statistics;

import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class OwnerTest {

    @Test
    void namesClassOfMethodWhoseDescriptorHoldsDots() {
        MatcherAssert.assertThat(
            "does not name the class of a method whose descriptor names a class with dots",
            new Owner(
                String.format(
                    "ua.Лог_$logger.warn%d(Ljava.lang.String;)Lua.Лог;", ThreadLocalRandom.current().nextInt(1, 100_000)
                )
            ).name(),
            Matchers.equalTo("ua.Лог_$logger")
        );
    }
}
