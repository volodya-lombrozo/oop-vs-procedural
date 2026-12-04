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
                    "%s & %.1f & %.1f & %.1f & %.1f & %.1f & %.1f & %.1f \\\\%n",
                    lib.name(),
                    lib.share("Static"),
                    lib.share("Instance Private"),
                    lib.share("Instance Other"),
                    lib.share("Constructors"),
                    new Shares(this.sites).share(lib.name(), "Static"),
                    new Shares(this.executed).share(lib.name(), "Static"),
                    new Shares(this.sites).share(lib.name(), "Unresolved")
                )
            )
            .collect(Collectors.joining("", "\\newcommand{\\declarationRows}{%\n", "}\n"));
    }
}
