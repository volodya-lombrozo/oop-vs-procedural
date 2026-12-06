package filter.tex;

import filter.program.FakeProgram;
import java.util.Arrays;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexProgramRowsTest {

    @Test
    void printsOneRowPerProgram() {
        MatcherAssert.assertThat(
            "does not print the code, description, and libraries of a program",
            new TexProgramRows(
                Arrays.asList(
                    new FakeProgram("umber-ŷak", "Ŵritten by hand on Zeta 0.7.1", "Zeta 0.7.1", "Ölm 12.3")
                )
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
                )
            ).text(),
            Matchers.startsWith("\\newcommand{\\programRows}{%\n")
        );
    }
}
