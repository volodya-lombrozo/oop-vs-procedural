package filter.tex;

import java.io.StringReader;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class TexSelflessNumberTest {

    @Test
    void printsMeanShareOfSelflessDeclarations() {
        MatcherAssert.assertThat(
            "does not print the mean share of declared instance methods that never use their object",
            new TexSelflessNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Selfless,\"Declared Selfless, %\",\"Executed Selfless, %\"\nA 1,3,4.0,1.0\nB 2,9,9.0,2.0\n"
                    )
                ),
                "selfless-declared-mean"
            ).text(),
            Matchers.equalTo("6.5%\n")
        );
    }

    @Test
    void printsLargestShareOfSelflessCalls() {
        MatcherAssert.assertThat(
            "does not print the largest share of executed calls that reach selfless methods, averaged over runs",
            new TexSelflessNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Selfless,\"Declared Selfless, %\",\"Executed Selfless, %\"\nA 1,3,4.0,1.0\nA 1,3,4.0,3.0\nB 2,9,9.0,1.5\n"
                    )
                ),
                "selfless-executed-max"
            ).text(),
            Matchers.equalTo("2.0%\n")
        );
    }

    @Test
    void printsNameOfLibraryWithLargestShare() {
        MatcherAssert.assertThat(
            "does not print the name of the library with the largest share of selfless declarations",
            new TexSelflessNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Selfless,\"Declared Selfless, %\",\"Executed Selfless, %\"\nÄrger 4,3,7.25,1.0\nÄrger 4,3,6.5,3.0\nŁódź 9,9,6.75,2.0\n"
                    )
                ),
                "selfless-declared-max-name"
            ).text(),
            Matchers.equalTo("Ärger 4%\n")
        );
    }

    @Test
    void sumsSelflessDeclarationsOverLibraries() {
        final int first = ThreadLocalRandom.current().nextInt(1000, 5000);
        final int second = ThreadLocalRandom.current().nextInt(1000, 5000);
        MatcherAssert.assertThat(
            "does not sum the selfless declarations of all libraries",
            new TexSelflessNumber(
                new Libraries(
                    () -> new StringReader(
                        String.format(
                            Locale.ROOT,
                            "Application,Declared Selfless,\"Declared Selfless, %%\",\"Executed Selfless, %%\"%nA 1,%d,4.0,1.0%nB 2,%d,9.0,2.0%n",
                            first,
                            second
                        )
                    )
                ),
                "selfless-count"
            ).text(),
            Matchers.equalTo(String.format(Locale.ROOT, "%,d%%%n", first + second))
        );
    }

    @Test
    void printsSelflessCallsOfOneLibrary() {
        MatcherAssert.assertThat(
            "does not print the share of selfless calls of one library under its name",
            new TexSelflessNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Selfless,\"Declared Selfless, %\",\"Executed Selfless, %\"\nЁлка Ultra 1,3,4.0,1.25\nB 2,9,9.0,2.0\n"
                    )
                ),
                "selfless-ёлка-ultra-1-executed"
            ).text(),
            Matchers.equalTo("1.3%\n")
        );
    }

    @Test
    void refusesUnknownName() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new TexSelflessNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Selfless,\"Declared Selfless, %\",\"Executed Selfless, %\"\nA 1,3,4.0,1.0\n"
                    )
                ),
                "selfless-nothing"
            ).text(),
            "prints a number that the selfless CSV does not have"
        );
    }

    @Test
    void printsMeanShareOfUnresolvedDeclarations() {
        MatcherAssert.assertThat(
            "does not print the mean share of declared instance methods whose ancestors are missing",
            new TexSelflessNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Declared Unresolved, %\",\"Executed Unresolved, %\"\nÆble 3,0.75,8.0\nÆble 3,0.75,6.0\nWölk 5,2.25,1.0\n"
                    )
                ),
                "selfless-unresolved-declared-mean"
            ).text(),
            Matchers.equalTo("1.5%\n")
        );
    }

    @Test
    void printsLargestShareOfUnresolvedCalls() {
        MatcherAssert.assertThat(
            "does not print the largest share of executed calls that reach methods whose ancestors are missing",
            new TexSelflessNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Declared Unresolved, %\",\"Executed Unresolved, %\"\nÆble 3,0.75,8.5\nÆble 3,0.75,6.5\nWölk 5,2.25,1.0\n"
                    )
                ),
                "selfless-unresolved-executed-max"
            ).text(),
            Matchers.equalTo("7.5%\n")
        );
    }

    @Test
    void printsMeanShareOfSelflessAndUnresolvedDeclarations() {
        final double[] shares = ThreadLocalRandom.current().ints(4, 0, 60).mapToDouble(value -> value / 4.0).toArray();
        MatcherAssert.assertThat(
            "does not print the mean share of declared instance methods that are selfless or unresolved together",
            new TexSelflessNumber(
                new Libraries(
                    () -> new StringReader(
                        String.format(
                            Locale.ROOT,
                            "Application,\"Declared Selfless, %%\",\"Declared Unresolved, %%\"%nÇay 7,%.2f,%.2f%nIğdır 1,%.2f,%.2f%n",
                            shares[0], shares[1], shares[2], shares[3]
                        )
                    )
                ),
                "selfless-generous-declared-mean"
            ).text(),
            Matchers.equalTo(String.format(Locale.ROOT, "%.1f%%%n", Arrays.stream(shares).sum() / 2))
        );
    }

    @Test
    void printsMeanShareOfCallsToSelflessAndUnresolvedMethods() {
        MatcherAssert.assertThat(
            "does not print the mean share of executed calls that reach selfless or unresolved methods together",
            new TexSelflessNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Declared Selfless, %\",\"Declared Unresolved, %\",\"Executed Selfless, %\",\"Executed Unresolved, %\"\nÇay 7,3.5,0.25,1.0,0.5\nÇay 7,3.5,0.25,2.0,0.5\nIğdır 1,5.75,1.5,4.0,1.0\n"
                    )
                ),
                "selfless-generous-executed-mean"
            ).text(),
            Matchers.equalTo("3.5%\n")
        );
    }

    @Test
    void sumsUnsourcedDeclarationsOverLibraries() {
        final int first = ThreadLocalRandom.current().nextInt(1000, 5000);
        final int second = ThreadLocalRandom.current().nextInt(1000, 5000);
        MatcherAssert.assertThat(
            "does not sum the declarations of classes without a production source over all libraries",
            new TexSelflessNumber(
                new Libraries(
                    () -> new StringReader(
                        String.format(
                            Locale.ROOT,
                            "Application,Declared Unsourced,\"Declared Selfless, %%\",\"Executed Selfless, %%\"%nŽaba 2,%d,4.0,1.0%nŽaba 2,%d,4.0,3.0%nKöy 8,%d,9.0,2.0%n",
                            first,
                            first,
                            second
                        )
                    )
                ),
                "selfless-unsourced"
            ).text(),
            Matchers.equalTo(String.format(Locale.ROOT, "%,d%%%n", first + second))
        );
    }
}
