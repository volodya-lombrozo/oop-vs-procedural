package filter.tex;

import java.io.StringReader;
import java.util.Locale;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexHistogramTest {

    @Test
    void plotsEveryColumnOfEveryLibrary() {
        MatcherAssert.assertThat(
            "does not plot the share of a column for a library",
            new TexHistogram(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Instance Private Methods, %\",\"Static Protected, %\"\nFoo 9,64.125,35.875\nBar 1,50,50\n"
                    )
                )
            ).text(),
            Matchers.containsString("(Foo 9,35.88)")
        );
    }

    @Test
    void namesEveryColumnInLegend() {
        MatcherAssert.assertThat(
            "does not name a column in the legend",
            new TexHistogram(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Instance Private Methods, %\",\"Static Protected, %\"\nFoo 9,64.125,35.875\n"
                    )
                )
            ).text(),
            Matchers.containsString("\\addlegendentry{Static Protected}")
        );
    }

    @Test
    void namesColorWithLatinDigitsUnderDefaultLocaleWithNativeDigits() {
        final Locale origin = Locale.getDefault();
        final String text;
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"));
            text = new TexHistogram(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Instance Private Methods, %\",\"Static Protected, %\"\nКедр 2,41.5,58.5\n"
                    )
                )
            ).text();
        } finally {
            Locale.setDefault(origin);
        }
        MatcherAssert.assertThat(
            "does not name a color with Latin digits under a default locale with native digits",
            text,
            Matchers.containsString("\\addplot[fill=blue!100!white, draw=none]")
        );
    }
}
