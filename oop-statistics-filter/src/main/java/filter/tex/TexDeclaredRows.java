package filter.tex;

import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Macro with rows of the table that puts the declared shares of static methods, private
 * instance methods, other instance methods, and constructors of each library next to the
 * share of its executed calls that reach static methods.
 */
public final class TexDeclaredRows implements Tex {

    private final Iterable<Library> declared;

    private final Iterable<Library> executed;

    public TexDeclaredRows(final Iterable<Library> declared, final Iterable<Library> executed) {
        this.declared = declared;
        this.executed = executed;
    }

    @Override
    public String text() {
        return StreamSupport.stream(this.declared.spliterator(), false)
            .map(
                lib -> String.format(
                    Locale.ROOT,
                    "%s & %.1f & %.1f & %.1f & %.1f & %.1f \\\\%n",
                    lib.name(),
                    lib.share("Static"),
                    lib.share("Instance Private"),
                    lib.share("Instance Other"),
                    lib.share("Constructors"),
                    new Executed(this.executed).share(lib.name(), "Static")
                )
            )
            .collect(Collectors.joining("", "\\newcommand{\\declarationRows}{%\n", "}\n"));
    }
}
