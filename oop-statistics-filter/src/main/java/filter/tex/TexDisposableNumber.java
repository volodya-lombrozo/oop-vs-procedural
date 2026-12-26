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
 * One number from the disposable CSV, found by its name, that the paper may input in its text:
 * how many allocation sites the libraries compile, how many of them create an object that
 * serves one call and is dropped, how many of these disposable sites allocate a class of their
 * own library, how many create an object whose one call returns a class of that object, how
 * many create an object whose constructor or call the analysis could not follow, and how many
 * sites of the probed runs could not be matched with the bytecode, all summed over the
 * libraries; the mean, the smallest, and the largest share of disposable sites, and of those
 * that allocate a class of the library, among the allocation sites of a library, and of the
 * executed allocations of a library that disposable sites, disposable sites of its own classes,
 * chained sites, unresolved sites, unmatched sites, and the sites of classes without a production
 * source made, averaged over the runs, with the name of the library that holds each largest
 * share; the mean share of the executed allocations that disposable, chained, unresolved, and
 * unmatched sites made together, which is what the disposable share would be if every chained,
 * unresolved, and unmatched site were disposable; and the count and the shares of one library,
 * under its name.
 */
public final class TexDisposableNumber implements Tex {

    private final Iterable<Library> libraries;

    private final String name;

    public TexDisposableNumber(final Iterable<Library> libraries, final String name) {
        this.libraries = libraries;
        this.name = name;
    }

    @Override
    public String text() {
        final List<Library> all = StreamSupport.stream(this.libraries.spliterator(), false)
            .collect(Collectors.toList());
        final Function<Double, String> brief = value -> new Decimal(value, 1).text();
        final Function<String, String> sum = column -> String.format(
            Locale.ROOT, "%,d", all.stream().mapToLong(lib -> lib.count(column)).sum()
        );
        final Map<String, Supplier<String>> numbers = new LinkedHashMap<>(0);
        numbers.put("disposable-sites", () -> sum.apply("Declared Sites"));
        numbers.put("disposable-count", () -> sum.apply("Declared Disposable"));
        numbers.put("disposable-own-count", () -> sum.apply("Declared Own Disposable"));
        numbers.put("disposable-chained-count", () -> sum.apply("Declared Chained"));
        numbers.put("disposable-unresolved-count", () -> sum.apply("Declared Unresolved"));
        numbers.put("disposable-unmatched-sites", () -> sum.apply("Unmatched Sites"));
        final Map<String, String> kinds = new LinkedHashMap<>(0);
        kinds.put("declared", "Declared Disposable");
        kinds.put("executed", "Executed Disposable");
        kinds.put("own-declared", "Declared Own Disposable");
        kinds.put("own-executed", "Executed Own Disposable");
        kinds.put("chained", "Executed Chained");
        kinds.put("unresolved", "Executed Unresolved");
        kinds.put("unmatched", "Executed Unmatched");
        kinds.put("unsourced", "Executed Unsourced");
        kinds.forEach(
            (kind, column) -> {
                numbers.put(
                    String.format("disposable-%s-mean", kind),
                    () -> brief.apply(all.stream().mapToDouble(lib -> lib.share(column)).average().getAsDouble())
                );
                numbers.put(
                    String.format("disposable-%s-min", kind),
                    () -> brief.apply(all.stream().mapToDouble(lib -> lib.share(column)).min().getAsDouble())
                );
                numbers.put(
                    String.format("disposable-%s-max", kind),
                    () -> brief.apply(all.stream().mapToDouble(lib -> lib.share(column)).max().getAsDouble())
                );
                numbers.put(
                    String.format("disposable-%s-max-name", kind),
                    () -> all.stream().max(Comparator.comparingDouble(lib -> lib.share(column))).get().name()
                );
            }
        );
        numbers.put(
            "disposable-generous-mean",
            () -> brief.apply(
                all.stream()
                    .mapToDouble(
                        lib -> lib.share("Executed Disposable") + lib.share("Executed Chained")
                            + lib.share("Executed Unresolved") + lib.share("Executed Unmatched")
                    )
                    .average().getAsDouble()
            )
        );
        all.forEach(
            lib -> {
                final String slug = lib.name().toLowerCase(Locale.ROOT).replace(' ', '-');
                numbers.put(
                    String.format("disposable-%s-count", slug),
                    () -> String.format(Locale.ROOT, "%,d", lib.count("Declared Disposable"))
                );
                kinds.forEach(
                    (kind, column) -> numbers.put(
                        String.format("disposable-%s-%s", slug, kind),
                        () -> brief.apply(lib.share(column))
                    )
                );
            }
        );
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' in the disposable CSV", this.name)
            );
        }
        return String.format("%s%%%n", numbers.get(this.name).get());
    }
}
