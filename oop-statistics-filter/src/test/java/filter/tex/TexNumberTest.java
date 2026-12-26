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
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\",\"Constructors, %\",\"Not Found Methods, %\"\nZyx Core 3.2,1,0,0,0,80,0,0,0,17.255,1.745\n"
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
                        "Application,Total,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\",\"Constructors, %\",\"Not Found Methods, %\"\nA 1,613,10,0,0,0,70,0,0,0,10,10\nB 2,47,5,0,0,0,81,0,0,0,4,10\n"
                    )
                ),
                "mean-instance"
            ).text(),
            Matchers.equalTo("75.5%\n")
        );
    }

    @Test
    void countsUnmatchedCallsAcrossLibraries() {
        MatcherAssert.assertThat(
            "does not count the calls that no compiled method matched across libraries",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Not Found Methods,\"Not Found Methods, %\"\nЛуг 1,400000,3000,0.75\nПоле 2,50,4,8\n"
                    )
                ),
                "count-unmatched"
            ).text(),
            Matchers.equalTo("3,004%\n")
        );
    }

    @Test
    void printsMostStrayCallsOfLibraryInRun() {
        MatcherAssert.assertThat(
            "does not print the most stray calls that a library made in one run",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Not Found Methods,Stray Methods\nЛуг 1,400000,3000,0\nЛуг 1,400000,3000,2\nПоле 2,9000,7000,0\nПоле 2,9000,7000,4321\nПоле 2,9000,7000,17\nСад 3,50,4,0\n"
                    )
                ),
                "peak-stray"
            ).text(),
            Matchers.equalTo("4321%\n")
        );
    }

    @Test
    void printsNoStrayCallsWhenNoRunMadeThem() {
        MatcherAssert.assertThat(
            "does not print zero when no library made a stray call in any run",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Not Found Methods,Stray Methods\nЛуг 1,400000,3000,0\nЛуг 1,390000,2900,0\nПоле 2,50,4,0\n"
                    )
                ),
                "peak-stray"
            ).text(),
            Matchers.equalTo("0%\n")
        );
    }

    @Test
    void countsLibraries() {
        MatcherAssert.assertThat(
            "does not print the number of libraries",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\",\"Constructors, %\",\"Not Found Methods, %\"\nA 1,613,10,0,0,0,70,0,0,0,10,10\nB 2,47,5,0,0,0,81,0,0,0,4,10\nC 3,2908,1,0,0,0,1,0,0,0,1,97\n"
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
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\"\nQ 7,40,0,0,0,60,0,0,0\n"
                    )
                ),
                "mean-ёлка"
            ).text(),
            "does not reject a number that the libraries CSV cannot give"
        );
    }

    @Test
    void printsPooledShareOfAllCalls() {
        MatcherAssert.assertThat(
            "does not print the static share of all calls pooled across libraries",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Static Public Methods,Static Private Methods,Static Package-Private Methods,Static Protected,Instance Public Methods,Instance Private Methods,Instance Package-Private Methods,Instance Protected,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\"\nQux 0.9,1013,97,0,0,0,916,0,0,0,9.5755,0,0,0,90.4245,0,0,0\nBar 4.1,23,19,0,0,0,4,0,0,0,82.6087,0,0,0,17.3913,0,0,0\n"
                    )
                ),
                "pooled-static"
            ).text(),
            Matchers.equalTo("11.2%\n")
        );
    }

    @Test
    void printsPooledShareWithoutOneLibrary() {
        MatcherAssert.assertThat(
            "does not print the pooled static share of all calls outside one library",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Static Public Methods,Static Private Methods,Static Package-Private Methods,Static Protected,Instance Public Methods,Instance Private Methods,Instance Package-Private Methods,Instance Protected,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\"\nQux 0.9,1013,97,0,0,0,916,0,0,0,9.5755,0,0,0,90.4245,0,0,0\nBar 4.1,23,19,0,0,0,4,0,0,0,82.6087,0,0,0,17.3913,0,0,0\n"
                    )
                ),
                "pooled-static-without-qux-0.9"
            ).text(),
            Matchers.equalTo("82.6%\n")
        );
    }

    @Test
    void namesLibraryThatMadeMostCalls() {
        MatcherAssert.assertThat(
            "does not name the library that made the most calls",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Static Public Methods,Static Private Methods,Static Package-Private Methods,Static Protected,Instance Public Methods,Instance Private Methods,Instance Package-Private Methods,Instance Protected,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\"\nQux 0.9,23,19,0,0,0,4,0,0,0,82.6087,0,0,0,17.3913,0,0,0\nДерби 10.1,1013,97,0,0,0,916,0,0,0,9.5755,0,0,0,90.4245,0,0,0\n"
                    )
                ),
                "largest-name"
            ).text(),
            Matchers.equalTo("Дерби 10.1%\n")
        );
    }

    @Test
    void printsPooledShareWithoutLibraryThatMadeMostCalls() {
        MatcherAssert.assertThat(
            "does not print the pooled static share of all calls outside the library that made the most calls",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Static Public Methods,Static Private Methods,Static Package-Private Methods,Static Protected,Instance Public Methods,Instance Private Methods,Instance Package-Private Methods,Instance Protected,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\"\nQux 0.9,1013,97,0,0,0,916,0,0,0,9.5755,0,0,0,90.4245,0,0,0\nBar 4.1,23,19,0,0,0,4,0,0,0,82.6087,0,0,0,17.3913,0,0,0\n"
                    )
                ),
                "pooled-static-without-largest"
            ).text(),
            Matchers.equalTo("82.6%\n")
        );
    }

    @Test
    void printsPortionOfCallsInOneLibrary() {
        MatcherAssert.assertThat(
            "does not print the portion of all calls made in one library",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Static Public Methods,Static Private Methods,Static Package-Private Methods,Static Protected,Instance Public Methods,Instance Private Methods,Instance Package-Private Methods,Instance Protected,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\"\nQux 0.9,1013,97,0,0,0,916,0,0,0,9.5755,0,0,0,90.4245,0,0,0\nBar 4.1,23,19,0,0,0,4,0,0,0,82.6087,0,0,0,17.3913,0,0,0\n"
                    )
                ),
                "qux-0.9-calls"
            ).text(),
            Matchers.equalTo("97.8%\n")
        );
    }

    @Test
    void printsMedianShareAcrossLibraries() {
        MatcherAssert.assertThat(
            "does not print the median static share across libraries",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\"\nA 1,613,2.5,0,0,0,97.5,0,0,0\nB 2,47,31,0,0,0,69,0,0,0\nC 3,2908,9.25,0,0,0,90.75,0,0,0\nD 4,75,4,0,0,0,96,0,0,0\n"
                    )
                ),
                "median-static"
            ).text(),
            Matchers.equalTo("6.6%\n")
        );
    }

    @Test
    void printsMinimumShareAcrossLibraries() {
        MatcherAssert.assertThat(
            "does not print the smallest static share across libraries",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\"\nA 1,613,2.5,0,0,0,97.5,0,0,0\nB 2,47,31,0,0,0,69,0,0,0\nC 3,2908,9.25,0,0,0,90.75,0,0,0\nD 4,75,4,0,0,0,96,0,0,0\n"
                    )
                ),
                "min-static"
            ).text(),
            Matchers.equalTo("2.5%\n")
        );
    }

    @Test
    void printsMaximumShareAcrossLibraries() {
        MatcherAssert.assertThat(
            "does not print the largest static share across libraries",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\"\nA 1,613,2.5,0,0,0,97.5,0,0,0\nB 2,47,31,0,0,0,69,0,0,0\nC 3,2908,9.25,0,0,0,90.75,0,0,0\nD 4,75,4,0,0,0,96,0,0,0\n"
                    )
                ),
                "max-static"
            ).text(),
            Matchers.equalTo("31.0%\n")
        );
    }

    @Test
    void printsWidestSpreadOfShareAcrossLibraries() {
        MatcherAssert.assertThat(
            "does not print the widest spread of the static share over the runs of any library",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nĄ 1,613,10,0,0,0\nĄ 1,47,12.5,0,0,0\nĆ 2,2908,30,0,0,0\nĆ 2,75,36.25,0,0,0\nĆ 2,613,31,0,0,0\n"
                    )
                ),
                "spread-static"
            ).text(),
            Matchers.equalTo("6.3%\n")
        );
    }

    @Test
    void rejectsSpreadOfSingleRun() {
        final TexNumber number = new TexNumber(
            new Libraries(
                () -> new StringReader("Application,Total,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nĘ 1,613,10,0,0,0\nĘ 1,47,12,0,0,0\nŃ 2,2908,30,0,0,0\n")
            ),
            "spread-static"
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            number::text,
            "does not reject the spread of a library that ran only once"
        );
    }

    @Test
    void printsLargestShareOfUnsourcedCalls() {
        MatcherAssert.assertThat(
            "does not print the largest share of calls that reach classes without a production source",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Unsourced Methods\nПул 5,800,468\nПул 5,1200,702\nКафка 3,1000,69\n"
                    )
                ),
                "max-unsourced"
            ).text(),
            Matchers.equalTo("58.5%\n")
        );
    }

    @Test
    void printsNameOfLibraryWithLargestShareOfUnsourcedCalls() {
        MatcherAssert.assertThat(
            "does not print the name of the library whose calls reach classes without a production source most",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Unsourced Methods\nNetty 4,400,10\nПул 5,800,468\nКафка 3,1000,69\n"
                    )
                ),
                "max-unsourced-name"
            ).text(),
            Matchers.equalTo("Пул 5%\n")
        );
    }

    @Test
    void printsShareOfUnsourcedCallsOfOneLibrary() {
        MatcherAssert.assertThat(
            "does not print the share of calls of one library that reach classes without a production source",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Unsourced Methods\nNetty 4.1,400,10\nКафка 3.4,1000,69\n"
                    )
                ),
                "netty-4.1-unsourced"
            ).text(),
            Matchers.equalTo("2.50%\n")
        );
    }

    @Test
    void readsUnsourcedCallsAmongColumnsOfTableOfLibraries() {
        MatcherAssert.assertThat(
            "does not read the calls of unsourced classes among the columns that the table of libraries holds",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Distinct Methods,Instance Private Methods,Instance Package-Private Methods,Instance Protected,Instance Public Methods,Static Private Methods,Static Package-Private Methods,Static Protected,Static Public Methods,Constructors,Synthetic Methods,Not Found Methods,Stray Methods,Unsourced Methods,\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\",\"Instance Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Static Public Methods, %\",\"Constructors, %\",\"Synthetic Methods, %\",\"Not Found Methods, %\"\n"
                        + "Ольха 2.7,40,2,0,10,0,0,0,30,0,0,0,0,0,0,10,0,25,0,0,0,75,0,0,0,0,0\n"
                    )
                ),
                "max-unsourced"
            ).text(),
            Matchers.equalTo("25.0%\n")
        );
    }

    @Test
    void keepsStaticShareOfLibraryWithUnsourcedCalls() {
        MatcherAssert.assertThat(
            "changes the static share of a library when some of its calls reach a class that no production source declares",
            new TexNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,Total,Distinct Methods,Instance Private Methods,Instance Package-Private Methods,Instance Protected,Instance Public Methods,Static Private Methods,Static Package-Private Methods,Static Protected,Static Public Methods,Constructors,Synthetic Methods,Not Found Methods,Stray Methods,Unsourced Methods,\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\",\"Instance Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Static Public Methods, %\",\"Constructors, %\",\"Synthetic Methods, %\",\"Not Found Methods, %\"\n"
                        + "Ольха 2.8,100,3,0,10,0,0,0,90,0,0,0,0,0,0,70,0,10,0,0,0,90,0,0,0,0,0\n"
                    )
                ),
                "mean-static"
            ).text(),
            Matchers.equalTo("90.0%\n")
        );
    }
}
