package filter.statistics;

import filter.app.FakeApp;
import filter.csv.Sheet;
import filter.tex.Libraries;
import filter.tex.TexDeclaredRows;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class StatisticsCaseCallSitesTest {

    @Test
    void namesSharesThatTableOfDeclarationsFinds(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/mu")).resolve("Fn.java"),
            String.join(
                "\n",
                "package mu;",
                "final class Fn {",
                "  static int id(int x) { return x; }",
                "  int go() {",
                "    return Fn.id(1) + Fn.id(2) + this.go() + this.go() + this.go() + this.go() + this.go()",
                "      + Math.abs(2) + nope.Gone.go();",
                "  }",
                "}"
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not name its shares as the table of declarations asks for them",
            new TexDeclaredRows(
                new Libraries(
                    () -> new StringReader(
                        "Application,\"Static Methods, %\",\"Instance Private Methods, %\",\"Instance Other Methods, %\",\"Constructors, %\"\nМю 0.5,12.4,6.3,70.2,11.1\n"
                    )
                ),
                new Libraries(() -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nМю 0.5,33.6,0,0,0\n")),
                new Libraries(
                    new Sheet(
                        new StatisticsCaseCallSites("Мю 0.5", new FakeApp(dir), Collections.emptyList(), "mu")
                    )
                )
            ).text(),
            Matchers.containsString("Мю 0.5 & 12.4 & 6.3 & 70.2 & 11.1 & 28.6 & 33.6 & 11.1 \\\\")
        );
    }
}
