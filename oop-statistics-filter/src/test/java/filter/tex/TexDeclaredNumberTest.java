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
                        "Application,\"Static Methods, %\",\"Instance Other Methods, %\",\"Instance Private Methods, %\"\nA 1,4,96,0\nB 2,9,91,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,50,0,0,0\nB 2,50,0,0,0\n"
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
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,1,0,0,0\nB 2,1,0,0,0\n"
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
                        "Application,\"Static Methods, %\",\"Constructors, %\",\"Instance Private Methods, %\"\nA 1,51,49,0\nB 2,50,50,0\nC 3,12,88,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nA 1,1,0,0,0\nB 2,1,0,0,0\nC 3,1,0,0,0\n"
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
                            "Application,\"Static Methods, %%\",\"Instance Private Methods, %%\"%nЖ 1,%.4f,0%nZ 2,%.4f,0%nQ 3,%.4f,0%n",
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
                            "Application,\"Static Private Methods, %%\",\"Static Public Methods, %%\",\"Static Package-Private Methods, %%\",\"Static Protected, %%\"%nQ 3,%.4f,1,0,0%nZ 2,%.4f,0,0,0%nЖ 1,0,%.4f,0,0%n",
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
                        "Application,\"Static Methods, %\",\"Constructors, %\",\"Instance Private Methods, %\"\nVert.X 4.4.4,6.2456,93.7544,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nVert.X 4.4.4,40,0,0,0\n"
                    )
                ),
                "declared-vert.x-4.4.4-static"
            ).text(),
            Matchers.equalTo("6.2%\n")
        );
    }

    @Test
    void namesOnlyLibraryWithMostlyStaticDeclarations() {
        MatcherAssert.assertThat(
            "does not name the only library that declares more static methods than other methods",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Other Methods, %\",\"Instance Private Methods, %\"\nÉchappe 7.0,71.5,28.5,0\nZork 2.3,12,88,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nÉchappe 7.0,3,0,0,0\nZork 2.3,3,0,0,0\n"
                    )
                ),
                "declared-static-above-half"
            ).text(),
            Matchers.equalTo("only in Échappe 7.0%\n")
        );
    }

    @Test
    void saysThatNoLibraryDeclaresMostlyStaticMethods() {
        MatcherAssert.assertThat(
            "does not say that no library declares more static methods than other methods",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Other Methods, %\",\"Instance Private Methods, %\"\nQux 1.1,49.5,50.5,0\nZork 2.3,3,97,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nQux 1.1,3,0,0,0\nZork 2.3,3,0,0,0\n"
                    )
                ),
                "declared-static-above-half"
            ).text(),
            Matchers.equalTo("in no library%\n")
        );
    }

    @Test
    void joinsTwoLibrariesWithMostlyStaticDeclarations() {
        MatcherAssert.assertThat(
            "does not join two libraries that declare mostly static methods with a conjunction",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Other Methods, %\",\"Instance Private Methods, %\"\nQux 1.1,61,39,0\nZork 2.3,3,97,0\nBaz 0.4,88,12,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nQux 1.1,3,0,0,0\nZork 2.3,3,0,0,0\nBaz 0.4,3,0,0,0\n"
                    )
                ),
                "declared-static-above-half"
            ).text(),
            Matchers.equalTo("only in Qux 1.1 and Baz 0.4%\n")
        );
    }

    @Test
    void listsThreeLibrariesWithMostlyStaticDeclarations() {
        MatcherAssert.assertThat(
            "does not list three libraries that declare mostly static methods with commas",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Other Methods, %\",\"Instance Private Methods, %\"\nQux 1.1,61,39,0\nZork 2.3,93,7,0\nBaz 0.4,88,12,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nQux 1.1,3,0,0,0\nZork 2.3,3,0,0,0\nBaz 0.4,3,0,0,0\n"
                    )
                ),
                "declared-static-above-half"
            ).text(),
            Matchers.equalTo("only in Qux 1.1, Zork 2.3, and Baz 0.4%\n")
        );
    }

    @Test
    void namesLibrariesWithMostlyBoundDeclarations() {
        MatcherAssert.assertThat(
            "does not add private instance methods to static ones when it names libraries above one half",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Private Methods, %\",\"Instance Other Methods, %\"\nQux 1.1,30,25,45\nZork 2.3,40,5,55\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nQux 1.1,3,0,0,0\nZork 2.3,3,0,0,0\n"
                    )
                ),
                "declared-bound-above-half"
            ).text(),
            Matchers.equalTo("only in Qux 1.1%\n")
        );
    }

    @Test
    void namesLibraryWithLargestStaticShareUpToOneHalf() {
        MatcherAssert.assertThat(
            "does not name the library with the largest static share that does not exceed one half",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Other Methods, %\",\"Instance Private Methods, %\"\nQux 1.1,77,23,0\nZork 2.3,41.5,58.5,0\nBaz 0.4,12,88,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nQux 1.1,3,0,0,0\nZork 2.3,3,0,0,0\nBaz 0.4,3,0,0,0\n"
                    )
                ),
                "declared-static-runner-up-name"
            ).text(),
            Matchers.equalTo("Zork 2.3%\n")
        );
    }

    @Test
    void printsLargestBoundShareUpToOneHalf() {
        MatcherAssert.assertThat(
            "does not print the largest statically bound share that does not exceed one half",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Private Methods, %\",\"Instance Other Methods, %\"\nQux 1.1,50,20,30\nZork 2.3,30.25,13.5,56.25\nBaz 0.4,2,2,96\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nQux 1.1,3,0,0,0\nZork 2.3,3,0,0,0\nBaz 0.4,3,0,0,0\n"
                    )
                ),
                "declared-bound-runner-up"
            ).text(),
            Matchers.equalTo("43.8%\n")
        );
    }

    @Test
    void namesLibraryWhoseStaticMethodsRunMostAboveTheirNumber() {
        MatcherAssert.assertThat(
            "does not name the library whose static share of executed calls is the largest multiple of its declared one",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Other Methods, %\",\"Instance Private Methods, %\"\nQux 1.1,40,60,0\nVért 4.4,5,95,0\nBaz 0.4,0,100,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nQux 1.1,90,0,0,0\nVért 4.4,30,0,0,0\nBaz 0.4,0,0,0,0\n"
                    )
                ),
                "declared-busiest-name"
            ).text(),
            Matchers.equalTo("Vért 4.4%\n")
        );
    }

    @Test
    void printsExecutedShareOfLibraryWhoseStaticMethodsRunMostAboveTheirNumber() {
        MatcherAssert.assertThat(
            "does not print the executed static share of the library whose static methods run most above their number",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Other Methods, %\",\"Instance Private Methods, %\"\nQux 1.1,40,60,0\nVért 4.4,5,95,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nQux 1.1,90,0,0,0\nVért 4.4,31.25,0,0,0\n"
                    )
                ),
                "declared-busiest-executed"
            ).text(),
            Matchers.equalTo("31.3%\n")
        );
    }

    @Test
    void rejectsLibraryThatWasNotExecuted() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nMissing 9,5,0\n")
                ),
                new Libraries(
                    () -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nOther 9,5,0,0,0\n")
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
                    () -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nK 1,5,0\n")
                ),
                new Libraries(
                    () -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nK 1,5,0,0,0\n")
                ),
                "declared-ёлка"
            ).text(),
            "does not reject a number that the declarations cannot give"
        );
    }

    @Test
    void countsLibrariesWhereStaticMethodsRunLessThanDeclared() {
        final double declared = ThreadLocalRandom.current().nextDouble(2, 40);
        MatcherAssert.assertThat(
            "does not count the libraries whose executed static share stays below the declared one",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        String.format(
                            Locale.ROOT,
                            "Application,\"Static Methods, %%\",\"Instance Private Methods, %%\"%nЖ 1,%.4f,0%nZ 2,%.4f,0%nQ 3,%.4f,0%n",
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
                            "Application,\"Static Private Methods, %%\",\"Static Public Methods, %%\",\"Static Package-Private Methods, %%\",\"Static Protected, %%\"%nQ 3,%.4f,1,0,0%nZ 2,%.4f,0,0,0%nЖ 1,0,%.4f,0,0%n",
                            declared,
                            declared - 1,
                            declared / 2
                        )
                    )
                ),
                "declared-quieter"
            ).text(),
            Matchers.equalTo("2%\n")
        );
    }

    @Test
    void printsMedianDifferenceBetweenExecutedAndDeclaredShares() {
        MatcherAssert.assertThat(
            "does not print the median of executed minus declared static shares",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nA 1,10,0\nB 2,20,0\nC 3,30,0\nD 4,40,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nD 4,41.5,0,0,0\nC 3,25.75,0,0,0\nB 2,10.5,0,0,0\nA 1,17,0,0,0\n"
                    )
                ),
                "declared-difference-median"
            ).text(),
            Matchers.equalTo("-1.4%\n")
        );
    }

    @Test
    void printsProbabilityOfDifferenceBetweenExecutedAndDeclaredShares() {
        MatcherAssert.assertThat(
            "does not print the probability of the signed-rank test of the paired shares",
            new TexDeclaredNumber(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nA 1,10,0\nB 2,20,0\nC 3,30,0\nD 4,40,0\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nD 4,36,0,0,0\nC 3,33,0,0,0\nB 2,18,0,0,0\nA 1,11,0,0,0\n"
                    )
                ),
                "declared-difference-probability"
            ).text(),
            Matchers.equalTo("0.88%\n")
        );
    }
}
