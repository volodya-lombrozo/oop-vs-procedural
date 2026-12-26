package filter.tex;

import java.io.StringReader;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class TexDisposableNumberTest {

    @Test
    void printsMeanShareOfDisposableAllocations() {
        MatcherAssert.assertThat(
            "does not print the mean share of executed allocations whose object serves one call",
            new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Disposable,\"Executed Disposable, %\",\"Executed Unmatched, %\"\nA 1,3,4.0,1.0\nB 2,9,9.0,2.0\n"
                    )
                ),
                "disposable-executed-mean"
            ).text(),
            Matchers.equalTo("6.5%\n")
        );
    }

    @Test
    void printsLargestShareOfUnmatchedAllocations() {
        MatcherAssert.assertThat(
            "does not print the largest share of executed allocations whose site stays unmatched, averaged over runs",
            new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Disposable,\"Executed Disposable, %\",\"Executed Unmatched, %\"\nA 1,3,4.0,1.0\nA 1,3,4.0,3.0\nB 2,9,9.0,1.5\n"
                    )
                ),
                "disposable-unmatched-max"
            ).text(),
            Matchers.equalTo("2.0%\n")
        );
    }

    @Test
    void printsNameOfLibraryWithLargestShare() {
        MatcherAssert.assertThat(
            "does not print the name of the library with the largest share of disposable allocations",
            new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Disposable,\"Executed Disposable, %\",\"Executed Unmatched, %\"\nÑandú 3,3,2.5,1.0\nÑandú 3,3,9.75,3.0\nÖl 8,9,5.9,1.5\n"
                    )
                ),
                "disposable-executed-max-name"
            ).text(),
            Matchers.equalTo("Ñandú 3%\n")
        );
    }

    @Test
    void sumsUnmatchedSitesOverLibraries() {
        final int first = ThreadLocalRandom.current().nextInt(1000, 5000);
        final int second = ThreadLocalRandom.current().nextInt(1000, 5000);
        MatcherAssert.assertThat(
            "does not sum the unmatched allocation sites of all libraries",
            new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        String.format(
                            Locale.ROOT,
                            "Application,Unmatched Sites,\"Executed Disposable, %%\"%nA 1,%d,4.0%nB 2,%d,9.0%n",
                            first,
                            second
                        )
                    )
                ),
                "disposable-unmatched-sites"
            ).text(),
            Matchers.equalTo(String.format(Locale.ROOT, "%,d%%%n", first + second))
        );
    }

    @Test
    void printsDisposableAllocationsOfOneLibrary() {
        MatcherAssert.assertThat(
            "does not print the share of disposable allocations of one library under its name",
            new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Disposable,\"Executed Disposable, %\"\nЁлка Ultra 1,3,1.25\nB 2,9,2.0\n"
                    )
                ),
                "disposable-ёлка-ultra-1-executed"
            ).text(),
            Matchers.equalTo("1.3%\n")
        );
    }

    @Test
    void refusesUnknownName() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Disposable,\"Executed Disposable, %\"\nA 1,3,4.0\n"
                    )
                ),
                "disposable-nothing"
            ).text(),
            "prints a number that the disposable CSV does not have"
        );
    }

    @Test
    void sumsUnresolvedSitesOverLibraries() {
        final int first = ThreadLocalRandom.current().nextInt(1000, 5000);
        final int second = ThreadLocalRandom.current().nextInt(1000, 5000);
        MatcherAssert.assertThat(
            "does not sum the declared allocation sites that the analysis cannot follow over all libraries",
            new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        String.format(
                            Locale.ROOT,
                            "Application,Declared Unresolved,\"Executed Unresolved, %%\"%nA 1,%d,4.0%nB 2,%d,9.0%n",
                            first,
                            second
                        )
                    )
                ),
                "disposable-unresolved-count"
            ).text(),
            Matchers.equalTo(String.format(Locale.ROOT, "%,d%%%n", first + second))
        );
    }

    @Test
    void printsLargestShareOfUnresolvedAllocations() {
        MatcherAssert.assertThat(
            "does not print the largest share of executed allocations whose site the analysis cannot follow",
            new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Unresolved,\"Executed Unresolved, %\"\nA 1,3,4.5\nA 1,3,2.5\nB 2,9,1.0\n"
                    )
                ),
                "disposable-unresolved-max"
            ).text(),
            Matchers.equalTo("3.5%\n")
        );
    }

    @Test
    void printsMeanShareOfAllocationsOfEverySiteNotKept() {
        final double[] shares = ThreadLocalRandom.current().ints(8, 0, 40).mapToDouble(value -> value / 4.0).toArray();
        MatcherAssert.assertThat(
            "does not print the mean share of executed allocations that disposable, chained, unresolved, and unmatched sites made together",
            new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        String.format(
                            Locale.ROOT,
                            "Application,\"Executed Disposable, %%\",\"Executed Chained, %%\",\"Executed Unresolved, %%\",\"Executed Unmatched, %%\"%nŽaba 2,%.2f,%.2f,%.2f,%.2f%nHéron 6,%.2f,%.2f,%.2f,%.2f%n",
                            shares[0], shares[1], shares[2], shares[3], shares[4], shares[5], shares[6], shares[7]
                        )
                    )
                ),
                "disposable-generous-mean"
            ).text(),
            Matchers.equalTo(
                String.format(Locale.ROOT, "%.1f%%%n", Arrays.stream(shares).sum() / 2)
            )
        );
    }

    @Test
    void printsMeanShareOfOwnDisposableAllocations() {
        MatcherAssert.assertThat(
            "does not print the mean share of executed allocations whose object of the library serves one call",
            new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Executed Disposable, %\",\"Executed Own Disposable, %\"\nÅs 4,7.5,2.25\nÆble 9,3.0,0.75\n"
                    )
                ),
                "disposable-own-executed-mean"
            ).text(),
            Matchers.equalTo("1.5%\n")
        );
    }

    @Test
    void printsNameOfLibraryWithLargestOwnShare() {
        MatcherAssert.assertThat(
            "does not print the name of the library with the largest share of own disposable allocations",
            new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Executed Disposable, %\",\"Executed Own Disposable, %\"\nÅs 4,9.5,0.25\nÆble 9,3.0,1.75\n"
                    )
                ),
                "disposable-own-executed-max-name"
            ).text(),
            Matchers.equalTo("Æble 9%\n")
        );
    }

    @Test
    void sumsOwnDisposableSitesOverLibraries() {
        final int first = ThreadLocalRandom.current().nextInt(1000, 5000);
        final int second = ThreadLocalRandom.current().nextInt(1000, 5000);
        MatcherAssert.assertThat(
            "does not sum the declared disposable sites that allocate classes of their library over all libraries",
            new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        String.format(
                            Locale.ROOT,
                            "Application,Declared Disposable,Declared Own Disposable,\"Executed Own Disposable, %%\"%nA 1,9999,%d,4.0%nB 2,9999,%d,9.0%n",
                            first,
                            second
                        )
                    )
                ),
                "disposable-own-count"
            ).text(),
            Matchers.equalTo(String.format(Locale.ROOT, "%,d%%%n", first + second))
        );
    }

    @Test
    void printsLargestShareOfUnsourcedAllocations() {
        MatcherAssert.assertThat(
            "does not print the largest share of executed allocations that classes without a production source made",
            new TexDisposableNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Disposable,\"Executed Unsourced, %\"\nПул 5,3,40.0\nПул 5,3,20.5\nКафка 3,9,7.25\n"
                    )
                ),
                "disposable-unsourced-max"
            ).text(),
            Matchers.equalTo("30.3%\n")
        );
    }
}
