package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexDisposableRowsTest {

    @Test
    void printsDisposableCountsAndSharesOfLibrary() {
        MatcherAssert.assertThat(
            "does not print the allocation sites, the disposable ones, and the shares of allocations of a library, the unresolved ones included",
            new TexDisposableRows(
                new Libraries(
                    () -> new StringReader(
                        String.join(
                            "\n",
                            "Application,Declared Sites,Declared Disposable,\"Executed Disposable, %\",\"Executed Chained, %\",\"Executed Unresolved, %\",\"Executed Unmatched, %\"",
                            "Ырк 0.3,4812,93,2.25,7.5,1.5,0.125",
                            "Ырк 0.3,4812,93,4.75,8.5,2.5,0.125"
                        )
                    )
                )
            ).text(),
            Matchers.containsString("Ырк 0.3 & 4,812 & 93 & 3.5 & 8.0 & 2.0 & 0.1 \\\\")
        );
    }

    @Test
    void wrapsRowsIntoMacro() {
        MatcherAssert.assertThat(
            "does not wrap the rows of the disposable table into a macro",
            new TexDisposableRows(
                new Libraries(
                    () -> new StringReader(
                        "Application,Declared Sites,Declared Disposable,\"Executed Disposable, %\",\"Executed Chained, %\",\"Executed Unresolved, %\",\"Executed Unmatched, %\"\nA 1,10,1,1.0,2.0,0.5,0.0\n"
                    )
                )
            ).text(),
            Matchers.startsWith("\\newcommand{\\disposableRows}{%\n")
        );
    }
}
