package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexSelflessRowsTest {

    @Test
    void printsSelflessCountsAndSharesOfLibrary() {
        MatcherAssert.assertThat(
            "does not print the instance methods, the selfless ones, their shares, and the unresolved ones of a library",
            new TexSelflessRows(
                new Libraries(
                    () -> new StringReader(
                        String.join(
                            "\n",
                            "Application,Declared Instance,Declared Unresolved,Declared Selfless,\"Declared Selfless, %\",\"Executed Selfless, %\"",
                            "Ырк 0.3,4812,7,93,1.9326,2.25",
                            "Ырк 0.3,4812,7,93,1.9326,4.75"
                        )
                    )
                )
            ).text(),
            Matchers.containsString("Ырк 0.3 & 4,812 & 93 & 1.9 & 3.5 & 7 \\\\")
        );
    }

    @Test
    void wrapsRowsIntoMacro() {
        MatcherAssert.assertThat(
            "does not wrap the rows of the selfless table into a macro",
            new TexSelflessRows(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Instance,Declared Unresolved,Declared Selfless,\"Declared Selfless, %\",\"Executed Selfless, %\"\nA 1,10,0,1,10.0,1.0\n"
                    )
                )
            ).text(),
            Matchers.startsWith("\\newcommand{\\selflessRows}{%\n")
        );
    }
}
