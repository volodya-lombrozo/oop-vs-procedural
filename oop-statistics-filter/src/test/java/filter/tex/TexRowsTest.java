package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexRowsTest {

    @Test
    void printsOneRowPerLibrary() {
        MatcherAssert.assertThat(
            "does not print static, instance, constructor and synthetic shares of a library",
            new TexRows(
                new Libraries(
                    () -> new StringReader(
                        String.join(
                            "\n",
                            "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\",\"Constructors, %\",\"Synthetic Methods, %\",\"Not Found Methods, %\"",
                            "Qwe 0.7.1,1.25,2.5,0,0,90.125,0,0,0,4,2.125,0"
                        )
                    )
                )
            ).text(),
            Matchers.containsString("Qwe 0.7.1 & 3.75 & 90.13 & 4.00 & 2.13 \\\\")
        );
    }

    @Test
    void wrapsRowsIntoMacro() {
        MatcherAssert.assertThat(
            "does not wrap the rows into a macro that a table can use",
            new TexRows(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\",\"Instance Public Methods, %\",\"Instance Private Methods, %\",\"Instance Package-Private Methods, %\",\"Instance Protected Methods, %\",\"Constructors, %\",\"Synthetic Methods, %\"\nЁж 2,10,0,0,0,84.5,0,0,0,3.25,2.25\n"
                    )
                )
            ).text(),
            Matchers.startsWith("\\newcommand{\\libraryRows}{%\n")
        );
    }
}
