package filter.tex;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class SignedRanksTest {

    @Test
    void findsProbabilityOfDifferencesOfOneSign() {
        final double step = ThreadLocalRandom.current().nextDouble(0.1, 9);
        MatcherAssert.assertThat(
            "does not give two chances in thirty-two to five differences of one sign",
            new SignedRanks(
                Arrays.asList(3 * step, step, 5 * step, 2 * step, 4 * step)
            ).probability(),
            Matchers.closeTo(0.0625, 1.0e-9)
        );
    }

    @Test
    void findsProbabilityOfDifferencesOfBothSigns() {
        final double step = ThreadLocalRandom.current().nextDouble(0.1, 9);
        MatcherAssert.assertThat(
            "does not count the rank sums of both tails among differences of both signs",
            new SignedRanks(
                Arrays.asList(-4 * step, step, -2 * step, 3 * step)
            ).probability(),
            Matchers.closeTo(0.875, 1.0e-9)
        );
    }

    @Test
    void keepsProbabilityOfBalancedDifferencesAtOne() {
        final double step = ThreadLocalRandom.current().nextDouble(0.1, 9);
        MatcherAssert.assertThat(
            "does not stop at one when the rank sums of both signs are equal",
            new SignedRanks(
                Arrays.asList(4 * step, -3 * step, step, -2 * step)
            ).probability(),
            Matchers.closeTo(1.0, 1.0e-9)
        );
    }

    @Test
    void rejectsTiedDifferences() {
        final double size = ThreadLocalRandom.current().nextDouble(0.1, 9);
        Assertions.assertThrows(
            IllegalArgumentException.class,
            new SignedRanks(Arrays.asList(size, -size, 2 * size))::probability,
            "does not reject two differences of the same size"
        );
    }

    @Test
    void rejectsZeroDifference() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            new SignedRanks(
                Arrays.asList(ThreadLocalRandom.current().nextDouble(0.1, 9), 0.0)
            )::probability,
            "does not reject a difference of zero"
        );
    }
}
