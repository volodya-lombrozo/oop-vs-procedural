package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class TexSitesNumberTest {

    @Test
    void printsMeanStaticShareOfCallSites() {
        MatcherAssert.assertThat(
            "does not print the mean share of call sites that reach static methods",
            new TexSitesNumber(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nA 1,4\nB 2,9\n")),
                new Libraries(() -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,5,0,0,0\nB 2,5,0,0,0\n")),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nA 1,12.5,3\nB 2,7.25,8\n"
                    )
                ),
                "sites-static-mean"
            ).text(),
            Matchers.equalTo("9.9%\n")
        );
    }

    @Test
    void printsLargestShareOfUnresolvedCallSites() {
        MatcherAssert.assertThat(
            "does not print the largest share of call sites that the solver could not resolve",
            new TexSitesNumber(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nA 1,4\nB 2,9\n")),
                new Libraries(() -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,5,0,0,0\nB 2,5,0,0,0\n")),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nA 1,12,31.25\nB 2,7,8\n"
                    )
                ),
                "sites-unresolved-max"
            ).text(),
            Matchers.equalTo("31.3%\n")
        );
    }

    @Test
    void countsLibrariesWhereCallSitesExceedDeclarations() {
        MatcherAssert.assertThat(
            "does not count the libraries whose static share of call sites exceeds that of declarations",
            new TexSitesNumber(
                new Libraries(
                    () -> new StringReader("Application,\"Static Methods, %\"\nA 1,4\nB 2,9\nC 3,20\n")
                ),
                new Libraries(
                    () -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,5,0,0,0\nB 2,5,0,0,0\nC 3,5,0,0,0\n")
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nA 1,12,1\nB 2,10,1\nC 3,19,1\n"
                    )
                ),
                "sites-above-declared"
            ).text(),
            Matchers.equalTo("2%\n")
        );
    }

    @Test
    void printsStaticShareOfCallSitesOfOneLibrary() {
        MatcherAssert.assertThat(
            "does not print the static share of call sites of a library found by its name",
            new TexSitesNumber(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nVert.X 4.4.4,6\n")),
                new Libraries(
                    () -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nVert.X 4.4.4,30,0,0,0\n")
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nVert.X 4.4.4,14.75,2\n"
                    )
                ),
                "sites-vert.x-4.4.4-static"
            ).text(),
            Matchers.equalTo("14.8%\n")
        );
    }

    @Test
    void countsLibrariesWithFewUnresolvedCallSites() {
        MatcherAssert.assertThat(
            "does not count the libraries where fewer than five percent of call sites stay unresolved",
            new TexSitesNumber(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nA 1,4\nB 2,9\nC 3,2\n")),
                new Libraries(
                    () -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,5,0,0,0\nB 2,5,0,0,0\nC 3,5,0,0,0\n")
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nA 1,12,4.99\nB 2,10,5\nC 3,1,0\n"
                    )
                ),
                "sites-covered"
            ).text(),
            Matchers.equalTo("2%\n")
        );
    }

    @Test
    void countsWellResolvedLibrariesWhereCallSitesExceedDeclarations() {
        MatcherAssert.assertThat(
            "does not count the well resolved libraries whose static share of call sites exceeds that of declarations",
            new TexSitesNumber(
                new Libraries(
                    () -> new StringReader("Application,\"Static Methods, %\"\nA 1,4\nB 2,9\nC 3,2\nD 4,3\n")
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,5,0,0,0\nB 2,5,0,0,0\nC 3,5,0,0,0\nD 4,5,0,0,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nA 1,12,1\nB 2,10,40\nC 3,1,0\nD 4,7,2\n"
                    )
                ),
                "sites-covered-above"
            ).text(),
            Matchers.equalTo("2%\n")
        );
    }

    @Test
    void countsWellResolvedBusyLibraries() {
        MatcherAssert.assertThat(
            "does not count the well resolved libraries whose static share of executed calls exceeds that of declarations",
            new TexSitesNumber(
                new Libraries(
                    () -> new StringReader("Application,\"Static Methods, %\"\nA 1,4\nB 2,9\nC 3,2\nD 4,3\n")
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,15,0,0,0\nB 2,25,0,0,0\nC 3,1,0,0,0\nD 4,8,0,0,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nA 1,12,1\nB 2,10,40\nC 3,1,0\nD 4,7,2\n"
                    )
                ),
                "sites-covered-busy"
            ).text(),
            Matchers.equalTo("2%\n")
        );
    }

    @Test
    void countsWellResolvedBusyLibrariesWhereCallSitesCoverExecution() {
        MatcherAssert.assertThat(
            "does not count the well resolved busy libraries whose call sites reach static methods as often as their executed calls",
            new TexSitesNumber(
                new Libraries(
                    () -> new StringReader("Application,\"Static Methods, %\"\nA 1,4\nB 2,9\nC 3,2\nD 4,3\n")
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,15,0,0,0\nB 2,25,0,0,0\nC 3,1,0,0,0\nD 4,6,0,0,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nA 1,12,1\nB 2,30,40\nC 3,1,0\nD 4,7,2\n"
                    )
                ),
                "sites-covered-cover"
            ).text(),
            Matchers.equalTo("1%\n")
        );
    }

    @Test
    void countsWellResolvedBusyLibrariesWhereCallSitesLieBetween() {
        MatcherAssert.assertThat(
            "does not count the well resolved busy libraries whose static share of call sites lies between those of declarations and executed calls",
            new TexSitesNumber(
                new Libraries(
                    () -> new StringReader("Application,\"Static Methods, %\"\nЁж 1,4\nB 2,9\nC 3,2\nD 4,5\nE 5,3\n")
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nЁж 1,15,0,0,0\nB 2,25,0,0,0\nC 3,6,0,0,0\nD 4,9,0,0,0\nE 5,1,0,0,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nЁж 1,12,1\nB 2,11,40\nC 3,7,0\nD 4,3,2\nE 5,2,1\n"
                    )
                ),
                "sites-covered-between"
            ).text(),
            Matchers.equalTo("1%\n")
        );
    }

    @Test
    void namesCoveredLibraryWhoseCallSitesRiseMostBetweenDeclarationsAndCalls() {
        MatcherAssert.assertThat(
            "does not name the covered library whose static share of call sites rises most above its declarations while staying below its calls",
            new TexSitesNumber(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nНетти 4.1,11\nB 2,5\nC 3,10\nD 4,2\n")),
                new Libraries(() -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nНетти 4.1,30,0,0,0\nB 2,12,0,0,0\nC 3,25,0,0,0\nD 4,40,0,0,0\n")),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nНетти 4.1,21,2\nB 2,10,1\nC 3,24,9\nD 4,45,1\n"
                    )
                ),
                "sites-between-name"
            ).text(),
            Matchers.equalTo("Нетти 4.1%\n")
        );
    }

    @Test
    void printsCallSiteShareOfCoveredLibraryBetweenDeclarationsAndCalls() {
        MatcherAssert.assertThat(
            "does not print the static share of call sites of the library that lies most between declarations and calls",
            new TexSitesNumber(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nA 1,11\nB 2,5\n")),
                new Libraries(() -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,30,0,0,0\nB 2,12,0,0,0\n")),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nA 1,20.95,2\nB 2,10,1\n"
                    )
                ),
                "sites-between-sites"
            ).text(),
            Matchers.equalTo("21.0%\n")
        );
    }

    @Test
    void namesLibraryWhoseCallsExceedItsCallSitesMost() {
        MatcherAssert.assertThat(
            "does not name the library whose static share of executed calls is the largest multiple of its share of call sites",
            new TexSitesNumber(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nA 1,6\nВерт 4.4,6\nC 3,50\n")),
                new Libraries(() -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,30,0,0,0\nВерт 4.4,41,0,0,0\nC 3,100,0,0,0\n")),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nA 1,12,1\nВерт 4.4,9,16\nC 3,54,0\n"
                    )
                ),
                "sites-far-name"
            ).text(),
            Matchers.equalTo("Верт 4.4%\n")
        );
    }

    @Test
    void passesOverLibraryWhoseCallsStayBelowItsDeclarations() {
        MatcherAssert.assertThat(
            "does not pass over the library whose static share of executed calls stays below that of its declarations",
            new TexSitesNumber(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nЭскейп 1.1,77\nВерт 4.4,6\n")),
                new Libraries(() -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nЭскейп 1.1,55,0,0,0\nВерт 4.4,27,0,0,0\n")),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nЭскейп 1.1,14,0\nВерт 4.4,10,1\n"
                    )
                ),
                "sites-far-name"
            ).text(),
            Matchers.equalTo("Верт 4.4%\n")
        );
    }

    @Test
    void printsUnresolvedShareOfLibraryWhoseCallsExceedItsCallSitesMost() {
        MatcherAssert.assertThat(
            "does not print the unresolved share of call sites of the library at the far end",
            new TexSitesNumber(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nA 1,6\nB 2,6\n")),
                new Libraries(() -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,30,0,0,0\nB 2,41,0,0,0\n")),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nA 1,12,1\nB 2,9,16.25\n"
                    )
                ),
                "sites-far-unresolved"
            ).text(),
            Matchers.equalTo("16.3%\n")
        );
    }

    @Test
    void rejectsUnknownName() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new TexSitesNumber(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nA 1,4\n")),
                new Libraries(() -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,5,0,0,0\n")),
                new Libraries(
                    () -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nA 1,3,1\n")
                ),
                "sites-ёлка"
            ).text(),
            "accepts a name of a number that does not exist"
        );
    }

    @Test
    void printsLimitOfUnresolvedCallSitesInWellResolvedLibrary() {
        MatcherAssert.assertThat(
            "does not print the share of unresolved call sites below which a library is well resolved",
            new TexSitesNumber(
                new Libraries(
                    () -> new StringReader("Application,\"Static Methods, %\"\nK 1,5\n")
                ),
                new Libraries(
                    () -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nK 1,5,0,0,0\n")
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nK 1,7,3.25\n"
                    )
                ),
                "sites-limit"
            ).text(),
            Matchers.equalTo("5%\n")
        );
    }
}
