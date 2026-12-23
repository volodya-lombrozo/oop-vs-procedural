package filter.tex;

import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Macro with rows of the table that puts the instance methods with a body of each library
 * next to the ones that never use their object and are candidates for static methods, their
 * share among the instance methods, the share of executed calls that reached them, averaged
 * over the runs, and the instance methods that could not be decided since an ancestor of
 * their class is missing.
 */
public final class TexSelflessRows implements Tex {

    private final Iterable<Library> libraries;

    public TexSelflessRows(final Iterable<Library> libraries) {
        this.libraries = libraries;
    }

    @Override
    public String text() {
        return StreamSupport.stream(this.libraries.spliterator(), false)
            .map(
                lib -> String.format(
                    Locale.ROOT,
                    "%s & %,d & %,d & %.1f & %.1f & %,d \\\\%n",
                    lib.name(),
                    lib.count("Declared Instance"),
                    lib.count("Declared Selfless"),
                    lib.share("Declared Selfless"),
                    lib.share("Executed Selfless"),
                    lib.count("Declared Unresolved")
                )
            )
            .collect(Collectors.joining("", "\\newcommand{\\selflessRows}{%\n", "}\n"));
    }
}
