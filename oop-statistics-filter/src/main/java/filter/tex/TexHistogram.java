package filter.tex;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Stacked bar chart with call shares of every method kind in every framework.
 */
public final class TexHistogram implements Tex {

    private final Iterable<Library> libraries;

    public TexHistogram(final Iterable<Library> libraries) {
        this.libraries = libraries;
    }

    @Override
    public String text() {
        final List<Library> all = StreamSupport.stream(this.libraries.spliterator(), false)
            .collect(Collectors.toList());
        final StringBuilder tex = new StringBuilder(0)
            .append("\\begin{tikzpicture}\n\\begin{axis}[\n")
            .append("  ybar stacked, bar width=7pt, width=0.9\\textwidth, height=7cm,\n")
            .append("  ymin=0, ymax=100, ylabel={Share of calls, \\%}, enlarge x limits=0.02,\n")
            .append("  xtick=data, x tick label style={rotate=60, anchor=east, font=\\scriptsize},\n")
            .append("  legend style={font=\\scriptsize, at={(0.5,1.03)}, anchor=south, draw=none},\n")
            .append("  legend columns=3, legend cell align=left,\n")
            .append("  symbolic x coords={")
            .append(all.stream().map(Library::name).collect(Collectors.joining(",")))
            .append("},\n]\n");
        int instance = 0;
        int statics = 0;
        for (final String column : all.get(0).shares().keySet()) {
            final String color;
            if (column.startsWith("Instance")) {
                instance += 1;
                color = String.format(Locale.ROOT, "blue!%d!white", 100 - 13 * (instance - 1));
            } else if (column.startsWith("Static")) {
                statics += 1;
                color = String.format(Locale.ROOT, "orange!%d!yellow", 100 - 30 * (statics - 1));
            } else if (column.startsWith("Constructors")) {
                color = "green!60!black";
            } else if (column.startsWith("Synthetic")) {
                color = "gray";
            } else {
                color = "black";
            }
            tex.append(String.format("\\addplot[fill=%s, draw=none] coordinates {", color))
                .append(
                    all.stream()
                        .map(
                            lib -> String.format(
                                "(%s,%s)", lib.name(), new Decimal(lib.shares().get(column), 2).text()
                            )
                        )
                        .collect(Collectors.joining(" "))
                )
                .append(String.format("};%n\\addlegendentry{%s}%n", column));
        }
        return tex.append("\\end{axis}\n\\end{tikzpicture}\n").toString();
    }
}
