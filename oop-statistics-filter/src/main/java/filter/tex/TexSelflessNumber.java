package filter.tex;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * One number from the selfless CSV, found by its name, that the paper may input in its text:
 * how many instance methods of the libraries never use their object and are candidates for
 * static methods, how many instance methods with a body they declare, how many never use
 * their object but a class of the library overrides them, how many could not be decided
 * since an ancestor of their class is missing, and how many belong to classes that no
 * production source declares, all summed over the libraries; the mean, the
 * smallest, and the largest share of selfless methods among the instance methods of a library,
 * and of the executed calls of a library that reached them, averaged over the runs, and the
 * same for unresolved methods, with the name of the library that holds each largest share;
 * the mean share of selfless and unresolved methods together, among the instance methods and
 * among the executed calls, which is what the selfless shares would be if every unresolved
 * method were selfless; and the count and the shares of one library, under its name.
 */
public final class TexSelflessNumber implements Tex {

    private final Iterable<Library> libraries;

    private final String name;

    public TexSelflessNumber(final Iterable<Library> libraries, final String name) {
        this.libraries = libraries;
        this.name = name;
    }

    @Override
    public String text() {
        final List<Library> all = StreamSupport.stream(this.libraries.spliterator(), false)
            .collect(Collectors.toList());
        final Function<Double, String> brief = value -> String.format(Locale.ROOT, "%.1f", value);
        final Function<String, String> sum = column -> String.format(
            Locale.ROOT, "%,d", all.stream().mapToLong(lib -> lib.count(column)).sum()
        );
        final Map<String, Supplier<String>> numbers = new LinkedHashMap<>(0);
        numbers.put("selfless-count", () -> sum.apply("Declared Selfless"));
        numbers.put("selfless-instance", () -> sum.apply("Declared Instance"));
        numbers.put("selfless-overridden", () -> sum.apply("Declared Overridden"));
        numbers.put("selfless-unresolved", () -> sum.apply("Declared Unresolved"));
        numbers.put("selfless-unsourced", () -> sum.apply("Declared Unsourced"));
        final Map<String, String> kinds = new LinkedHashMap<>(0);
        kinds.put("declared", "Declared Selfless");
        kinds.put("executed", "Executed Selfless");
        kinds.put("unresolved-declared", "Declared Unresolved");
        kinds.put("unresolved-executed", "Executed Unresolved");
        kinds.forEach(
            (kind, column) -> {
                numbers.put(
                    String.format("selfless-%s-mean", kind),
                    () -> brief.apply(all.stream().mapToDouble(lib -> lib.share(column)).average().getAsDouble())
                );
                numbers.put(
                    String.format("selfless-%s-min", kind),
                    () -> brief.apply(all.stream().mapToDouble(lib -> lib.share(column)).min().getAsDouble())
                );
                numbers.put(
                    String.format("selfless-%s-max", kind),
                    () -> brief.apply(all.stream().mapToDouble(lib -> lib.share(column)).max().getAsDouble())
                );
                numbers.put(
                    String.format("selfless-%s-max-name", kind),
                    () -> all.stream().max(Comparator.comparingDouble(lib -> lib.share(column))).get().name()
                );
            }
        );
        numbers.put(
            "selfless-generous-declared-mean",
            () -> brief.apply(
                all.stream().mapToDouble(lib -> lib.share("Declared Selfless") + lib.share("Declared Unresolved"))
                    .average().getAsDouble()
            )
        );
        numbers.put(
            "selfless-generous-executed-mean",
            () -> brief.apply(
                all.stream().mapToDouble(lib -> lib.share("Executed Selfless") + lib.share("Executed Unresolved"))
                    .average().getAsDouble()
            )
        );
        all.forEach(
            lib -> {
                final String slug = lib.name().toLowerCase(Locale.ROOT).replace(' ', '-');
                numbers.put(
                    String.format("selfless-%s-count", slug),
                    () -> String.format(Locale.ROOT, "%,d", lib.count("Declared Selfless"))
                );
                kinds.forEach(
                    (kind, column) -> numbers.put(
                        String.format("selfless-%s-%s", slug, kind),
                        () -> brief.apply(lib.share(column))
                    )
                );
            }
        );
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' in the selfless CSV", this.name)
            );
        }
        return String.format("%s%%%n", numbers.get(this.name).get());
    }
}
