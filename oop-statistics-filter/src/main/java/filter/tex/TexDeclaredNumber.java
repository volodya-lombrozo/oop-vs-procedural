package filter.tex;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * One number about the methods that libraries declare, found by its name, that the paper
 * inputs in its text: a summary of declared static shares, a count of libraries that meet
 * a condition, or the declared static or statically bound share of one library.
 */
public final class TexDeclaredNumber implements Tex {

    private final Iterable<Library> declared;

    private final Iterable<Library> executed;

    private final String name;

    public TexDeclaredNumber(
        final Iterable<Library> declared,
        final Iterable<Library> executed,
        final String name
    ) {
        this.declared = declared;
        this.executed = executed;
        this.name = name;
    }

    @Override
    public String text() {
        final List<Library> all = StreamSupport.stream(this.declared.spliterator(), false)
            .collect(Collectors.toList());
        final Shares runs = new Shares(this.executed);
        final Map<String, String> numbers = new LinkedHashMap<>(0);
        numbers.put("declared-count", String.valueOf(all.size()));
        numbers.put(
            "declared-static-mean",
            String.format(
                Locale.ROOT, "%.1f",
                all.stream().mapToDouble(lib -> lib.share("Static")).average().getAsDouble()
            )
        );
        numbers.put(
            "declared-static-min",
            String.format(
                Locale.ROOT, "%.1f",
                all.stream().mapToDouble(lib -> lib.share("Static")).min().getAsDouble()
            )
        );
        numbers.put(
            "declared-static-max",
            String.format(
                Locale.ROOT, "%.1f",
                all.stream().mapToDouble(lib -> lib.share("Static")).max().getAsDouble()
            )
        );
        numbers.put(
            "declared-bound-max",
            String.format(
                Locale.ROOT, "%.1f",
                all.stream()
                    .mapToDouble(lib -> lib.share("Static") + lib.share("Instance Private"))
                    .max()
                    .getAsDouble()
            )
        );
        numbers.put(
            "declared-static-majority",
            String.valueOf(all.stream().filter(lib -> lib.share("Static") > 50).count())
        );
        numbers.put(
            "declared-busier",
            String.valueOf(
                all.stream()
                    .filter(lib -> runs.share(lib.name(), "Static") > lib.share("Static"))
                    .count()
            )
        );
        all.forEach(
            lib -> {
                final String slug = lib.name().toLowerCase(Locale.ROOT).replace(' ', '-');
                numbers.put(
                    String.format("declared-%s-static", slug),
                    String.format(Locale.ROOT, "%.1f", lib.share("Static"))
                );
                numbers.put(
                    String.format("declared-%s-bound", slug),
                    String.format(Locale.ROOT, "%.1f", lib.share("Static") + lib.share("Instance Private"))
                );
            }
        );
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' in the declarations CSV", this.name)
            );
        }
        return String.format("%s%%%n", numbers.get(this.name));
    }
}
