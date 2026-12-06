package filter.tex;

import filter.selection.Criteria;
import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexSelectionRowsTest {

    @Test
    void marksFailingValues() {
        MatcherAssert.assertThat(
            "does not mark in bold the values that fail their criteria",
            new TexSelectionRows(
                () -> new StringReader(
                    "Framework,Stars,Forks,Lines,Created,Listed,Fetched,Pinned,Profiled\nĐerby,379,143,352660,2011-06-19,false,2026-12-06,2023-02-26,2023-05-03\n"
                ),
                new Criteria(300, 150, 20_000, 5)
            ).text(),
            Matchers.containsString("Đerby & 379 & \\textbf{143} & 352,660 & 2011-06-19 & \\textbf{no} \\\\")
        );
    }

    @Test
    void wrapsRowsIntoMacro() {
        MatcherAssert.assertThat(
            "does not wrap the rows into the selection macro",
            new TexSelectionRows(
                () -> new StringReader(
                    "Framework,Stars,Forks,Lines,Created,Listed,Fetched,Pinned,Profiled\nŴox,9001,700,40000,2009-01-02,true,2026-12-06,2023-02-26,2023-05-03\n"
                ),
                new Criteria(300, 150, 20_000, 5)
            ).text(),
            Matchers.startsWith("\\newcommand{\\selectionRows}{%\n")
        );
    }
}
