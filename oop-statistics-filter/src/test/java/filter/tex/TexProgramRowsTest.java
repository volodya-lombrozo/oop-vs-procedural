package filter.tex;

import filter.program.FakeProgram;
import java.io.StringReader;
import java.util.Arrays;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class TexProgramRowsTest {

    @Test
    void printsOneRowPerProgram() {
        MatcherAssert.assertThat(
            "does not print the code, description, and libraries of a program",
            new TexProgramRows(
                Arrays.asList(
                    new FakeProgram("umber-ŷak", "Ŵritten by hand on Zeta 0.7.1", "Zeta 0.7.1", "Ölm 12.3")
                ),
                new Libraries(() -> new StringReader("Application,Total\nÖlm 12.3,4\nZeta 0.7.1,9\n"))
            ).text(),
            Matchers.containsString("umber-ŷak & Ŵritten by hand on Zeta 0.7.1 & Zeta 0.7.1, Ölm 12.3 \\\\")
        );
    }

    @Test
    void wrapsRowsIntoMacro() {
        MatcherAssert.assertThat(
            "does not wrap the rows into the program macro",
            new TexProgramRows(
                Arrays.asList(
                    new FakeProgram("q", "Downloaded as a binary", "Qux 3"),
                    new FakeProgram("w", "Cloned from a guide", "Wox 9.1", "Vyr 2")
                ),
                new Libraries(() -> new StringReader("Application,Total\nQux 3,1\nWox 9.1,2\nVyr 2,3\n"))
            ).text(),
            Matchers.startsWith("\\newcommand{\\programRows}{%\n")
        );
    }

    @Test
    void listsOnlyLibrariesThatStudyKeeps() {
        MatcherAssert.assertThat(
            "does not leave a library that the study dropped out of the row of its program",
            new TexProgramRows(
                Arrays.asList(
                    new FakeProgram("ĵade-elk", "Ŝhipped as a sample", "Ŭnit 4.0", "Ĥalo 1.1", "Ĉoda 22")
                ),
                new Libraries(() -> new StringReader("Application,Total\nĈoda 22,61\nŬnit 4.0,5\n"))
            ).text(),
            Matchers.containsString("ĵade-elk & Ŝhipped as a sample & Ŭnit 4.0, Ĉoda 22 \\\\")
        );
    }

    @Test
    void refusesProgramWithoutLibraries() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new TexProgramRows(
                Arrays.asList(new FakeProgram("ŝ", "Built from a tag", "Ĝem 3")),
                new Libraries(() -> new StringReader("Application,Total\nŴax 8,17\n"))
            ).text(),
            "does not refuse a program none of whose libraries the study keeps"
        );
    }
}
