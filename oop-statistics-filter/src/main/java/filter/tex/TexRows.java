package filter.tex;

import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Macro with rows of the table with static, instance, constructor, and synthetic call shares per framework.
 */
public final class TexRows implements Tex {

    private final Iterable<Library> libraries;

    public TexRows(final Iterable<Library> libraries) {
        this.libraries = libraries;
    }

    @Override
    public String text() {
        return StreamSupport.stream(this.libraries.spliterator(), false)
            .map(
                lib -> String.format(
                    Locale.ROOT,
                    "%s & %s & %s & %s & %s \\\\%n",
                    lib.name(),
                    new Decimal(lib.share("Static"), 2).text(),
                    new Decimal(lib.share("Instance"), 2).text(),
                    new Decimal(lib.share("Constructors"), 2).text(),
                    new Decimal(lib.share("Synthetic"), 2).text()
                )
            )
            .collect(Collectors.joining("", "\\newcommand{\\libraryRows}{%\n", "}\n"));
    }
}
