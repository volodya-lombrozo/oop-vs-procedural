package filter.tex;

import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Macro with rows of the table that puts the declared shares of static methods, private
 * instance methods, other instance methods, and constructors of each library next to the
 * share of its call sites that reach static methods, the share of its executed calls that
 * reach static methods, and the share of its call sites that could not be resolved.
 */
public final class TexDeclaredRows implements Tex {

    private final Iterable<Library> declared;

    private final Iterable<Library> executed;

    private final Iterable<Library> sites;

    public TexDeclaredRows(
        final Iterable<Library> declared,
        final Iterable<Library> executed,
        final Iterable<Library> sites
    ) {
        this.declared = declared;
        this.executed = executed;
        this.sites = sites;
    }

    @Override
    public String text() {
        return StreamSupport.stream(this.declared.spliterator(), false)
            .map(
                lib -> String.format(
                    Locale.ROOT,
                    "%s & %s & %s & %s & %s & %s & %s & %s \\\\%n",
                    lib.name(),
                    new Decimal(lib.share("Static"), 1).text(),
                    new Decimal(lib.share("Instance Private"), 1).text(),
                    new Decimal(lib.share("Instance Other"), 1).text(),
                    new Decimal(lib.share("Constructors"), 1).text(),
                    new Decimal(new Shares(this.sites).share(lib.name(), "Static"), 1).text(),
                    new Decimal(new Shares(this.executed, 4).share(lib.name(), "Static"), 1).text(),
                    new Decimal(new Shares(this.sites).share(lib.name(), "Unresolved"), 1).text()
                )
            )
            .collect(Collectors.joining("", "\\newcommand{\\declarationRows}{%\n", "}\n"));
    }
}
