package filter.tex;

import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Macro with rows of the table that splits the calls that the classes of each library made in
 * the probed runs by how the JVM binds them, splits the calls that dispatch on their receiver
 * by how many receiver classes and target methods their sites saw, and gives the objects that
 * the library allocated per request, each as the average over the probed runs.
 */
public final class TexDispatchRows implements Tex {

    private final Iterable<Library> rows;

    public TexDispatchRows(final Iterable<Library> rows) {
        this.rows = rows;
    }

    @Override
    public String text() {
        return StreamSupport.stream(this.rows.spliterator(), false)
            .map(
                lib -> String.format(
                    Locale.ROOT,
                    "%s & %s & %s & %s & %s & %s & %s & %s & %s & %d \\\\%n",
                    lib.name(),
                    new Decimal(lib.share("Static Calls"), 1).text(),
                    new Decimal(lib.share("Special Calls"), 1).text(),
                    new Decimal(lib.share("Dispatched Calls"), 1).text(),
                    new Decimal(lib.share("One Receiver"), 1).text(),
                    new Decimal(lib.share("Two Receivers"), 1).text(),
                    new Decimal(lib.share("More Receivers"), 1).text(),
                    new Decimal(lib.share("One Target"), 1).text(),
                    new Decimal(lib.share("Megamorphic Calls"), 1).text(),
                    lib.count("Allocations per Request")
                )
            )
            .collect(Collectors.joining("", "\\newcommand{\\dispatchRows}{%\n", "}\n"));
    }
}
