package filter.tex;

import java.util.AbstractMap;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * One number from the libraries CSV, found by its name, that the paper inputs in its text:
 * a share of one library, a summary of the shares across libraries, a share of all
 * calls pooled across libraries, or the widest spread of a share over the runs of a library.
 * The library that made the most calls has names of its own, so that the paper never names
 * it by hand.
 * The most stray calls that a library made in one run come without a separator of thousands,
 * since a premise of the paper reads them as a number.
 * The calls that reached classes without a production source are a part of the other calls,
 * not a kind of their own, so their share of the calls of a library, its largest value, and the
 * library that holds it come from the counts, not from a share column.
 * The static and the instance calls each sum the four columns of their kind, one for each
 * access, and refuse a CSV with any other number of them, so that a renamed column fails
 * instead of shrinking the sum.
 */
public final class TexNumber implements Tex {

    private final Iterable<Library> libraries;

    private final String name;

    public TexNumber(final Iterable<Library> libraries, final String name) {
        this.libraries = libraries;
        this.name = name;
    }

    @Override
    public String text() {
        final List<Library> all = StreamSupport.stream(this.libraries.spliterator(), false)
            .collect(Collectors.toList());
        final Function<Library, String> slug = lib -> lib.name().toLowerCase(Locale.ROOT)
            .replace(' ', '-');
        final Function<Double, String> brief = value -> new Decimal(value, 1).text();
        final BiFunction<List<Library>, Map.Entry<String, Integer>, Double> pooled = (some, columns) ->
            100.0 * some.stream().mapToLong(lib -> lib.count(columns.getKey(), columns.getValue())).sum()
                / some.stream().mapToLong(Library::calls).sum();
        final Map<String, Map.Entry<String, Integer>> kinds = new LinkedHashMap<>(0);
        kinds.put("static", new AbstractMap.SimpleImmutableEntry<>("Static", 4));
        kinds.put("instance", new AbstractMap.SimpleImmutableEntry<>("Instance", 4));
        kinds.put("constructors", new AbstractMap.SimpleImmutableEntry<>("Constructors", 1));
        kinds.put("synthetic", new AbstractMap.SimpleImmutableEntry<>("Synthetic", 1));
        kinds.put("unmatched", new AbstractMap.SimpleImmutableEntry<>("Not Found", 1));
        final Map<String, Supplier<String>> numbers = new LinkedHashMap<>(0);
        numbers.put("libraries-count", () -> String.valueOf(all.size()));
        all.forEach(
            lib -> numbers.put(
                String.format("%s-calls", slug.apply(lib)),
                () -> brief.apply(
                    100.0 * lib.calls() / all.stream().mapToLong(Library::calls).sum()
                )
            )
        );
        final Library largest = all.stream().max(Comparator.comparingLong(Library::calls)).get();
        numbers.put("largest-name", largest::name);
        numbers.put(
            "largest-calls",
            () -> brief.apply(100.0 * largest.calls() / all.stream().mapToLong(Library::calls).sum())
        );
        kinds.forEach(
            (kind, columns) -> {
                numbers.put(
                    String.format("mean-%s", kind),
                    () -> brief.apply(
                        all.stream().mapToDouble(lib -> lib.share(columns.getKey(), columns.getValue())).average().getAsDouble()
                    )
                );
                numbers.put(
                    String.format("median-%s", kind),
                    () -> {
                        final double[] sorted = all.stream()
                            .mapToDouble(lib -> lib.share(columns.getKey(), columns.getValue()))
                            .sorted()
                            .toArray();
                        return brief.apply(
                            (sorted[(sorted.length - 1) / 2] + sorted[sorted.length / 2]) / 2
                        );
                    }
                );
                numbers.put(
                    String.format("min-%s", kind),
                    () -> brief.apply(
                        all.stream().mapToDouble(lib -> lib.share(columns.getKey(), columns.getValue())).min().getAsDouble()
                    )
                );
                numbers.put(
                    String.format("max-%s", kind),
                    () -> brief.apply(
                        all.stream().mapToDouble(lib -> lib.share(columns.getKey(), columns.getValue())).max().getAsDouble()
                    )
                );
                numbers.put(
                    String.format("spread-%s", kind),
                    () -> {
                        all.stream().filter(lib -> lib.runs() < 2).findFirst().ifPresent(
                            lib -> {
                                throw new IllegalStateException(
                                    String.format("The library %s ran %d times, too few to show a spread", lib.name(), lib.runs())
                                );
                            }
                        );
                        return brief.apply(
                            all.stream().mapToDouble(lib -> lib.high(columns.getKey(), columns.getValue()) - lib.low(columns.getKey(), columns.getValue())).max().getAsDouble()
                        );
                    }
                );
                numbers.put(
                    String.format("count-%s", kind),
                    () -> String.format(
                        Locale.ROOT, "%,d", all.stream().mapToLong(lib -> lib.count(columns.getKey(), columns.getValue())).sum()
                    )
                );
                numbers.put(
                    String.format("pooled-%s", kind),
                    () -> brief.apply(pooled.apply(all, columns))
                );
                numbers.put(
                    String.format("pooled-%s-without-largest", kind),
                    () -> brief.apply(
                        pooled.apply(
                            all.stream().filter(other -> other != largest).collect(Collectors.toList()),
                            columns
                        )
                    )
                );
                all.forEach(
                    lib -> {
                        numbers.put(
                            String.format("%s-%s", slug.apply(lib), kind),
                            () -> new Decimal(lib.share(columns.getKey(), columns.getValue()), 2).text()
                        );
                        numbers.put(
                            String.format("pooled-%s-without-%s", kind, slug.apply(lib)),
                            () -> brief.apply(
                                pooled.apply(
                                    all.stream()
                                        .filter(other -> other != lib)
                                        .collect(Collectors.toList()),
                                    columns
                                )
                            )
                        );
                    }
                );
            }
        );
        final Function<Library, Double> unsourced = lib -> 100.0 * lib.count("Unsourced Methods") / lib.calls();
        numbers.put(
            "max-unsourced",
            () -> brief.apply(all.stream().mapToDouble(unsourced::apply).max().getAsDouble())
        );
        numbers.put(
            "max-unsourced-name",
            () -> all.stream().max(Comparator.comparingDouble(unsourced::apply)).get().name()
        );
        all.forEach(
            lib -> numbers.put(
                String.format("%s-unsourced", slug.apply(lib)),
                () -> new Decimal(unsourced.apply(lib), 2).text()
            )
        );
        numbers.put(
            "peak-stray",
            () -> String.valueOf(all.stream().mapToLong(lib -> lib.peak("Stray Methods")).max().getAsLong())
        );
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' in the libraries CSV", this.name)
            );
        }
        return String.format("%s%%%n", numbers.get(this.name).get());
    }
}
