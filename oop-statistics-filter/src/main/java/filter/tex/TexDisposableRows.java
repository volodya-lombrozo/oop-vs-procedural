package filter.tex;

import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Macro with rows of the table that puts the allocation sites of each library next to the
 * ones that create an object which serves one call and is dropped, and next to the shares of
 * the executed allocations of the library that such disposable sites made, that sites whose
 * one call returns a class of their object made, that sites whose constructor or call the
 * analysis could not follow made, and that sites which could not be matched with the bytecode
 * made, averaged over the runs.
 */
public final class TexDisposableRows implements Tex {

    private final Iterable<Library> libraries;

    public TexDisposableRows(final Iterable<Library> libraries) {
        this.libraries = libraries;
    }

    @Override
    public String text() {
        return StreamSupport.stream(this.libraries.spliterator(), false)
            .map(
                lib -> String.format(
                    Locale.ROOT,
                    "%s & %,d & %,d & %s & %s & %s & %s \\\\%n",
                    lib.name(),
                    lib.count("Declared Sites"),
                    lib.count("Declared Disposable"),
                    new Decimal(lib.share("Executed Disposable"), 1).text(),
                    new Decimal(lib.share("Executed Chained"), 1).text(),
                    new Decimal(lib.share("Executed Unresolved"), 1).text(),
                    new Decimal(lib.share("Executed Unmatched"), 1).text()
                )
            )
            .collect(Collectors.joining("", "\\newcommand{\\disposableRows}{%\n", "}\n"));
    }
}
