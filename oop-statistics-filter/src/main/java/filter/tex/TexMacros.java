package filter.tex;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Macros with call shares of every framework and their means across all frameworks.
 */
public final class TexMacros implements Tex {

    private final Iterable<Library> libraries;

    public TexMacros(final Iterable<Library> libraries) {
        this.libraries = libraries;
    }

    @Override
    public String text() {
        final List<Library> all = StreamSupport.stream(this.libraries.spliterator(), false)
            .collect(Collectors.toList());
        final StringBuilder tex = new StringBuilder(0)
            .append("\\newcommand{\\stat}[2]{\\ifcsname oop/#1/#2\\endcsname\\csname oop/#1/#2\\endcsname")
            .append("\\else\\PackageError{macros}{No statistics for #1/#2}{}\\fi}\n")
            .append(String.format("\\newcommand{\\librariesCount}{%d}%n", all.size()));
        for (final String[] kind : new String[][] {
            {"static", "Static", "Static"},
            {"instance", "Instance", "Instance"},
            {"constructors", "Constructors", "Constructors"},
            {"other", "Not Found", "Other"},
        }) {
            tex.append(
                String.format(
                    Locale.ROOT,
                    "\\newcommand{\\mean%s}{%.1f}%n",
                    kind[2],
                    all.stream().mapToDouble(lib -> lib.share(kind[1])).average().getAsDouble()
                )
            );
            all.forEach(
                lib -> tex.append(
                    String.format(
                        Locale.ROOT,
                        "\\expandafter\\def\\csname oop/%s/%s\\endcsname{%.2f}%n",
                        lib.name(),
                        kind[0],
                        lib.share(kind[1])
                    )
                )
            );
        }
        return tex.toString();
    }
}
