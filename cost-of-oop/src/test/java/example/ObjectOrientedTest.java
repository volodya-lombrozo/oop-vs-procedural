package example;

import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class ObjectOrientedTest {

    @Test
    void sumsHalvesOfFortyMillionNumbers() {
        MatcherAssert.assertThat(
            "does not sum the halves of the first forty million numbers",
            ObjectOriented.sum(),
            Matchers.equalTo((int) (20_000_000L * 19_999_999L))
        );
    }
}
