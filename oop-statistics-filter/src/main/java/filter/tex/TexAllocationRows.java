package filter.tex;

import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Macro with rows of the table that gives, for each program, the requests that it served and
 * the bytes that it allocated per request with the escape analysis of C2 and without it, the
 * share of these bytes that escape analysis removed, with the least and the most that its runs
 * allow, the same share with the same range for the escape analysis of Graal, and the objects
 * that its classes outside the JDK allocated per request.
 */
public final class TexAllocationRows implements Tex {

    private final Iterable<Library> rows;

    public TexAllocationRows(final Iterable<Library> rows) {
        this.rows = rows;
    }

    @Override
    public String text() {
        return StreamSupport.stream(this.rows.spliterator(), false)
            .map(
                program -> String.format(
                    Locale.ROOT,
                    "%s & %d & %d & %d & %d & %.1f & %.1f & %.1f & %.1f & %.1f & %.1f & %d \\\\%n",
                    program.name(),
                    program.count("Requests On"),
                    program.count("Bytes On"),
                    program.count("Requests Off"),
                    program.count("Bytes Off"),
                    program.share("Removed Bytes"),
                    program.share("Least Removed Bytes"),
                    program.share("Most Removed Bytes"),
                    program.share("Graal Removed Bytes"),
                    program.share("Graal Least Removed Bytes"),
                    program.share("Graal Most Removed Bytes"),
                    program.count("Allocations per Request")
                )
            )
            .collect(Collectors.joining("", "\\newcommand{\\allocationRows}{%\n", "}\n"));
    }
}
