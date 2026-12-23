package filter.tex;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class DecimalTest {

    @Test
    void printsShareThatRoundsToZeroFromBelowWithoutSign() {
        MatcherAssert.assertThat(
            "does not drop the sign of a share that rounds to zero from below",
            new Decimal(-ThreadLocalRandom.current().nextDouble(0.0001, 0.049), 1).text(),
            Matchers.equalTo("0.0")
        );
    }

    @Test
    void printsNegativeZeroWithoutSign() {
        MatcherAssert.assertThat(
            "does not drop the sign of a negative zero",
            new Decimal(-0.0, 1).text(),
            Matchers.equalTo("0.0")
        );
    }

    @Test
    void printsTinyNegativeShareWithTwoDigitsWithoutSign() {
        MatcherAssert.assertThat(
            "does not drop the sign of a share that rounds to zero with two digits",
            new Decimal(-ThreadLocalRandom.current().nextDouble(0.0001, 0.0049), 2).text(),
            Matchers.equalTo("0.00")
        );
    }

    @Test
    void keepsSignOfNegativeShareThatRoundsAwayFromZero() {
        MatcherAssert.assertThat(
            "does not keep the sign of a negative share that rounds to a nonzero number",
            new Decimal(-1.06, 1).text(),
            Matchers.equalTo("-1.1")
        );
    }

    @Test
    void keepsSignOfNegativeShareAtHalfStep() {
        MatcherAssert.assertThat(
            "does not keep the sign of a negative share that rounds half away from zero",
            new Decimal(-0.05, 1).text(),
            Matchers.equalTo("-0.1")
        );
    }

    @Test
    void printsPositiveShareAsFormatDoes() {
        final double share = ThreadLocalRandom.current().nextDouble(0, 100);
        MatcherAssert.assertThat(
            "does not print a positive share as the plain format does",
            new Decimal(share, 2).text(),
            Matchers.equalTo(String.format(Locale.ROOT, "%.2f", share))
        );
    }

    @Test
    void printsLatinDigitsUnderDefaultLocaleWithNativeDigits() {
        final Locale origin = Locale.getDefault();
        final double share = ThreadLocalRandom.current().nextDouble(0, 100);
        final String text;
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"));
            text = new Decimal(share, 2).text();
        } finally {
            Locale.setDefault(origin);
        }
        MatcherAssert.assertThat(
            "does not print a share with Latin digits under a default locale with native digits",
            text,
            Matchers.equalTo(String.format(Locale.ROOT, "%.2f", share))
        );
    }
}
