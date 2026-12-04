package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class TexNumberTest {

    @Test
    void printsShareOfOneLibrary() {
        MatcherAssert.assertThat(
            "does not print the constructor share of a library",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Instance Public Methods, %\",\"Constructors, %\",\"Not Found Methods, %\"\nZyx Core 3.2,1,80,17.255,1.745\n"
                    )
                ),
                "zyx-core-3.2-constructors"
            ).text(),
            Matchers.equalTo("17.26%\n")
        );
    }

    @Test
    void printsMeanShareAcrossLibraries() {
        MatcherAssert.assertThat(
            "does not print the mean instance share across libraries",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Instance Public Methods, %\",\"Constructors, %\",\"Not Found Methods, %\"\nA 1,10,70,10,10\nB 2,5,81,4,10\n"
                    )
                ),
                "mean-instance"
            ).text(),
            Matchers.equalTo("75.5%\n")
        );
    }

    @Test
    void countsLibraries() {
        MatcherAssert.assertThat(
            "does not print the number of libraries",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Instance Public Methods, %\",\"Constructors, %\",\"Not Found Methods, %\"\nA 1,10,70,10,10\nB 2,5,81,4,10\nC 3,1,1,1,97\n"
                    )
                ),
                "libraries-count"
            ).text(),
            Matchers.equalTo("3%\n")
        );
    }

    @Test
    void rejectsUnknownNumber() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Instance Public Methods, %\"\nQ 7,40,60\n"
                    )
                ),
                "mean-ёлка"
            ).text(),
            "does not reject a number that the libraries CSV cannot give"
        );
    }
}
