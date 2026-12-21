package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexDeclaredRowsTest {

    @Test
    void printsDeclaredSharesNextToCallSitesAndExecutedStaticShare() {
        MatcherAssert.assertThat(
            "does not print the declared shares of a library next to its call sites and executed static share",
            new TexDeclaredRows(
                new Libraries(
                    () -> new StringReader(
                        String.join(
                            "\n",
                            "Application,Static Methods,\"Static Methods, %\",\"Instance Private Methods, %\",\"Instance Other Methods, %\",\"Constructors, %\"",
                            "Ырк 0.3,17,8.25,4.5,80.125,7.125"
                        )
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Private Methods, %\",\"Static Public Methods, %\",\"Instance Public Methods, %\"\nЫрк 0.3,10,15.5,74.5\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Constructors, %\",\"Unresolved Calls, %\"\nЫрк 0.3,13.75,86.25,4.25\n"
                    )
                )
            ).text(),
            Matchers.containsString("Ырк 0.3 & 8.3 & 4.5 & 80.1 & 7.1 & 13.8 & 25.5 & 4.3 \\\\")
        );
    }

    @Test
    void wrapsRowsIntoMacro() {
        MatcherAssert.assertThat(
            "does not wrap the declaration rows into a macro that a table can use",
            new TexDeclaredRows(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Private Methods, %\",\"Instance Other Methods, %\",\"Constructors, %\"\nЁж 2,10,6.5,79.25,4.25\n"
                    )
                ),
                new Libraries(
                    () -> new StringReader("Application,\"Static Public Methods, %\"\nЁж 2,30\n")
                ),
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nЁж 2,5,1\n"
                    )
                )
            ).text(),
            Matchers.startsWith("\\newcommand{\\declarationRows}{%\n")
        );
    }
}
