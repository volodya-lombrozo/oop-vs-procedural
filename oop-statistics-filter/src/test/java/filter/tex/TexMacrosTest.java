package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexMacrosTest {

    @Test
    void definesStatisticsOfEachLibrary() {
        MatcherAssert.assertThat(
            "does not define the constructor share of a library",
            new TexMacros(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Instance Public Methods, %\",\"Constructors, %\",\"Not Found Methods, %\"\nZyx 3.2,1,80,17.255,1.745\n"
                    )
                )
            ).text(),
            Matchers.containsString("\\csname oop/Zyx 3.2/constructors\\endcsname{17.26}")
        );
    }

    @Test
    void definesMeanShareAcrossLibraries() {
        MatcherAssert.assertThat(
            "does not define the mean instance share across libraries",
            new TexMacros(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Instance Public Methods, %\",\"Constructors, %\",\"Not Found Methods, %\"\nA 1,10,70,10,10\nB 2,5,81,4,10\n"
                    )
                )
            ).text(),
            Matchers.containsString("\\newcommand{\\meanInstance}{75.5}")
        );
    }

    @Test
    void countsLibraries() {
        MatcherAssert.assertThat(
            "does not define the number of libraries",
            new TexMacros(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Instance Public Methods, %\",\"Constructors, %\",\"Not Found Methods, %\"\nA 1,10,70,10,10\nB 2,5,81,4,10\nC 3,1,1,1,97\n"
                    )
                )
            ).text(),
            Matchers.containsString("\\newcommand{\\librariesCount}{3}")
        );
    }
}
