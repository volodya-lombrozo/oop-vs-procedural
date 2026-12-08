package filter.tex;

import java.io.StringReader;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class TexDeclaredNumberTest {

    @Test
    void printsMeanDeclaredStaticShare() {
        MatcherAssert.assertThat(
            "does not print the mean share of declared static methods",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Other Methods, %\"\nA 1,4,96\nB 2,9,91\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\"\nA 1,50\nB 2,50\n"
                    )
                ),
                "declared-static-mean"
            ).text(),
            Matchers.equalTo("6.5%\n")
        );
    }

    @Test
    void printsLargestShareOfStaticallyBoundDeclarations() {
        MatcherAssert.assertThat(
            "does not add private instance methods to static ones in the largest bound share",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Private Methods, %\",\"Instance Other Methods, %\"\nA 1,4,30,66\nB 2,20,1,79\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\"\nA 1,1\nB 2,1\n"
                    )
                ),
                "declared-bound-max"
            ).text(),
            Matchers.equalTo("34.0%\n")
        );
    }

    @Test
    void countsLibrariesWhereStaticMethodsAreMajority() {
        MatcherAssert.assertThat(
            "does not count the libraries that declare more static methods than all others",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Constructors, %\"\nA 1,51,49\nB 2,50,50\nC 3,12,88\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\"\nA 1,1\nB 2,1\nC 3,1\n"
                    )
                ),
                "declared-static-majority"
            ).text(),
            Matchers.equalTo("1%\n")
        );
    }

    @Test
    void countsLibrariesWhereStaticMethodsRunMoreThanDeclared() {
        final double declared = ThreadLocalRandom.current().nextDouble(1, 40);
        MatcherAssert.assertThat(
            "does not count the libraries whose executed static share exceeds the declared one",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        String.format(
                            Locale.ROOT,
                            "Application,\"Static Methods, %%\"%nЖ 1,%.4f%nZ 2,%.4f%nQ 3,%.4f%n",
                            declared,
                            declared,
                            declared
                        )
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        String.format(
                            Locale.ROOT,
                            "Application,\"Static Private Methods, %%\",\"Static Public Methods, %%\"%nQ 3,%.4f,1%nZ 2,%.4f,0%nЖ 1,0,%.4f%n",
                            declared,
                            declared - 1,
                            declared / 2
                        )
                    )
                ),
                "declared-busier"
            ).text(),
            Matchers.equalTo("1%\n")
        );
    }

    @Test
    void printsDeclaredStaticShareOfOneLibrary() {
        MatcherAssert.assertThat(
            "does not print the declared static share of one library",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Constructors, %\"\nVert.X 4.4.4,6.2456,93.7544\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\"\nVert.X 4.4.4,40\n"
                    )
                ),
                "declared-vert.x-4.4.4-static"
            ).text(),
            Matchers.equalTo("6.2%\n")
        );
    }

    @Test
    void printsStaticallyBoundShareOfOneLibrary() {
        MatcherAssert.assertThat(
            "does not add private instance methods to static ones in the bound share of one library",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Private Methods, %\",\"Instance Other Methods, %\"\nÉchappe 7.0,31.25,12.5,56.25\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\"\nÉchappe 7.0,3\n"
                    )
                ),
                "declared-échappe-7.0-bound"
            ).text(),
            Matchers.equalTo("43.8%\n")
        );
    }

    @Test
    void rejectsLibraryThatWasNotExecuted() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader("Application,\"Static Methods, %\"\nMissing 9,5\n")
                ),
                new Libraries(
                    () -> new StringReader("Application,\"Static Public Methods, %\"\nOther 9,5\n")
                ),
                "declared-busier"
            ).text(),
            "does not reject a declared library that has no executed counterpart"
        );
    }

    @Test
    void rejectsUnknownNumber() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader("Application,\"Static Methods, %\"\nK 1,5\n")
                ),
                new Libraries(
                    () -> new StringReader("Application,\"Static Public Methods, %\"\nK 1,5\n")
                ),
                "declared-ёлка"
            ).text(),
            "does not reject a number that the declarations cannot give"
        );
    }
}
