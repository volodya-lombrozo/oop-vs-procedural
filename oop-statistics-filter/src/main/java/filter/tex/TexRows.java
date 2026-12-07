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
                    "%s & %.2f & %.2f & %.2f & %.2f \\\\%n",
                    lib.name(),
                    lib.share("Static"),
                    lib.share("Instance"),
                    lib.share("Constructors"),
                    lib.share("Synthetic")
                )
            )
            .collect(Collectors.joining("", "\\newcommand{\\libraryRows}{%\n", "}\n"));
    }
}
