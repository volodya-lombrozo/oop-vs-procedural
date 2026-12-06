package filter.tex;

import filter.workload.FakeWorkload;
import java.util.Arrays;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexWorkloadRowsTest {

    @Test
    void printsOneRowPerWorkload() {
        MatcherAssert.assertThat(
            "does not print the request, threads, pause, methods, and requests served of a program",
            new TexWorkloadRows(
                Arrays.asList(
                    new FakeWorkload("ochre-öwl", "HTTP \\texttt{GET} \\path{/z}", 3, 70, 4321, 987)
                )
            ).text(),
            Matchers.containsString("ochre-öwl & HTTP \\texttt{GET} \\path{/z} & 3 & 70 & 4321 & 987 \\\\")
        );
    }

    @Test
    void wrapsRowsIntoMacro() {
        MatcherAssert.assertThat(
            "does not wrap the rows into the workload macro",
            new TexWorkloadRows(
                Arrays.asList(
                    new FakeWorkload("a", "JDBC \\texttt{SELECT}", 1, 2, 3, 4),
                    new FakeWorkload("b", "Kafka \\texttt{Produce}", 5, 6, 7, 8)
                )
            ).text(),
            Matchers.startsWith("\\newcommand{\\workloadRows}{%\n")
        );
    }
}
