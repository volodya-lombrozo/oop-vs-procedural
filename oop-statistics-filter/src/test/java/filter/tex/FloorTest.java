package filter.tex;

import java.io.StringReader;
import java.util.stream.Collectors;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class FloorTest {

    @Test
    void keepsLibraryThatEntersAsManyMethodsAsItDemands() {
        MatcherAssert.assertThat(
            "does not keep exactly the libraries that entered at least as many methods as the floor demands",
            new Floor(
                new Libraries(() -> new StringReader("Application,Total,Distinct Methods\nÅs 1,900,37\nBø 2,70000,36\nCé 3,5,412\n")),
                37L
            ).kept().stream().map(Library::name).collect(Collectors.toList()),
            Matchers.contains("Ås 1", "Cé 3")
        );
    }

    @Test
    void averagesMethodsOverRunsOfLibrary() {
        MatcherAssert.assertThat(
            "does not compare the floor with the methods of a library averaged over its runs",
            new Floor(
                new Libraries(() -> new StringReader("Application,Distinct Methods\nÆ 3,30\nÆ 3,81\nØ 7,60\nØ 7,43\n")),
                55L
            ).kept().stream().map(Library::name).collect(Collectors.toList()),
            Matchers.contains("Æ 3")
        );
    }

    @Test
    void listsLibrariesBelowIt() {
        MatcherAssert.assertThat(
            "does not list the libraries that entered fewer methods than the floor demands",
            new Floor(
                new Libraries(() -> new StringReader("Application,Distinct Methods\nÞ 1,8\nÐ 2,9\nŊ 4,13\n")),
                9L
            ).dropped().stream().map(Library::name).collect(Collectors.toList()),
            Matchers.contains("Þ 1")
        );
    }

    @Test
    void keepsRowsOfOtherCsvByNamesOfLibraries() {
        MatcherAssert.assertThat(
            "does not keep the rows of another CSV whose libraries stay above the floor",
            new Floor(
                new Libraries(() -> new StringReader("Application,Distinct Methods\nŽ 1,3\nŠ 2,211\nČ 5,64\n")),
                64L
            ).kept(
                new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nČ 5,1.5\nŽ 1,12.25\nŠ 2,0\n"))
            ).stream().map(Library::name).collect(Collectors.toList()),
            Matchers.contains("Č 5", "Š 2")
        );
    }

    @Test
    void refusesLibraryThatNoRunLists() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Floor(
                new Libraries(() -> new StringReader("Application,Distinct Methods\nŁ 6,19\n")),
                4L
            ).kept(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nŁ 6,2\nŃ 9,71\n"))
            ),
            "does not refuse a library whose methods no run counted"
        );
    }

    @Test
    void refusesLibraryWithoutCountedMethods() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new Floor(
                new Libraries(() -> new StringReader("Application,Total\nŦ 3,512\n")),
                0L
            ).kept(),
            "does not refuse a library whose distinct methods the CSV does not count"
        );
    }

    @Test
    void refusesLibraryThatEnteredNoMethod() {
        MatcherAssert.assertThat(
            "does not name the library whose traced runs entered no method",
            Assertions.assertThrows(
                IllegalStateException.class,
                () -> new Floor(
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods\nĶ 8,512,0\n")),
                    0L
                ).kept()
            ).getMessage(),
            Matchers.equalTo("The traced runs entered no method of the library 'Ķ 8'")
        );
    }
}
