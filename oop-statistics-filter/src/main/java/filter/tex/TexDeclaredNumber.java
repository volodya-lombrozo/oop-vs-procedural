package filter.tex;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * One number about the methods that libraries declare, found by its name, that the paper
 * inputs in its text: a summary of declared static shares, a count of libraries that meet
 * a condition, or the declared static share of one library.
 * Some names stand for the text that the numbers decide, so that the paper never names a
 * library by hand: the libraries whose static or statically bound declarations exceed one
 * half, the library that comes closest to one half from below, and the library whose static
 * methods run the most often for their number.
 * Other names compare the executed static share of each library with its declared one:
 * the libraries where it is larger or smaller, the median of the paired differences, and the
 * probability that the signed-rank test gives to them.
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
        numbers.put(
            "declared-quieter",
            String.valueOf(
                all.stream()
                    .filter(lib -> runs.share(lib.name(), "Static") < lib.share("Static"))
                    .count()
            )
        );
        final List<Double> differences = all.stream()
            .map(lib -> runs.share(lib.name(), "Static") - lib.share("Static"))
            .sorted()
            .collect(Collectors.toList());
        numbers.put(
            "declared-difference-median",
            String.format(
                Locale.ROOT, "%.1f",
                (differences.get((differences.size() - 1) / 2) + differences.get(differences.size() / 2)) / 2
            )
        );
        if ("declared-difference-probability".equals(this.name)) {
            numbers.put(
                this.name,
                String.format(Locale.ROOT, "%.2f", new SignedRanks(differences).probability())
            );
        }
        final Map<String, ToDoubleFunction<Library>> kinds = new LinkedHashMap<>(0);
        kinds.put("static", lib -> lib.share("Static"));
        kinds.put("bound", lib -> lib.share("Static") + lib.share("Instance Private"));
        kinds.forEach(
            (kind, share) -> {
                numbers.put(
                    String.format("declared-%s-above-half", kind),
                    this.where(
                        all.stream()
                            .filter(lib -> share.applyAsDouble(lib) > 50)
                            .map(Library::name)
                            .collect(Collectors.toList())
                    )
                );
                all.stream()
                    .filter(lib -> share.applyAsDouble(lib) <= 50)
                    .max(Comparator.comparingDouble(share))
                    .ifPresent(
                        lib -> {
                            numbers.put(String.format("declared-%s-runner-up-name", kind), lib.name());
                            numbers.put(
                                String.format("declared-%s-runner-up", kind),
                                String.format(Locale.ROOT, "%.1f", share.applyAsDouble(lib))
                            );
                        }
                    );
            }
        );
        all.stream()
            .filter(lib -> lib.share("Static") > 0)
            .max(Comparator.comparingDouble(lib -> runs.share(lib.name(), "Static") / lib.share("Static")))
            .ifPresent(
                lib -> {
                    numbers.put("declared-busiest-name", lib.name());
                    numbers.put("declared-busiest-static", String.format(Locale.ROOT, "%.1f", lib.share("Static")));
                    numbers.put(
                        "declared-busiest-executed",
                        String.format(Locale.ROOT, "%.1f", runs.share(lib.name(), "Static"))
                    );
                }
            );
        all.forEach(
            lib -> numbers.put(
                String.format(
                    "declared-%s-static",
                    lib.name().toLowerCase(Locale.ROOT).replace(' ', '-')
                ),
                String.format(Locale.ROOT, "%.1f", lib.share("Static"))
            )
        );
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' in the declarations CSV", this.name)
            );
        }
        return String.format("%s%%%n", numbers.get(this.name));
    }

    private String where(final List<String> names) {
        final String where;
        if (names.isEmpty()) {
            where = "in no library";
        } else if (names.size() == 1) {
            where = String.format("only in %s", names.get(0));
        } else if (names.size() == 2) {
            where = String.format("only in %s and %s", names.get(0), names.get(1));
        } else {
            where = String.format(
                "only in %s, and %s",
                String.join(", ", names.subList(0, names.size() - 1)),
                names.get(names.size() - 1)
            );
        }
        return where;
    }
}
