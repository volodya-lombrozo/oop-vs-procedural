package filter.tex;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * One number about the call sites that libraries contain, found by its name, that the
 * paper inputs in its text: a summary of the static shares of call sites or of the shares
 * of unresolved call sites, a count of libraries where the static share of call sites lies
 * above that of declarations, the limit of unresolved call sites below which a library
 * counts as well resolved, the count of such libraries, how many of them have a static share of call sites above that of
 * declarations, a static share of executed calls above that of declarations, and also a
 * static share of call sites at least as high as that of executed calls or lying between
 * that of declarations and that of executed calls, or the static share of call sites of
 * one library.
 * Some names stand for the library that the numbers pick as an example: the covered library
 * whose static share of call sites rises the most above that of declarations while staying
 * below that of executed calls, and the library whose static share of executed calls is the
 * largest multiple of its static share of call sites, among the libraries where it exceeds
 * that of declarations.
 */
public final class TexSitesNumber implements Tex {

    private final Iterable<Library> declared;

    private final Iterable<Library> executed;

    private final Iterable<Library> sites;

    private final String name;

    public TexSitesNumber(
        final Iterable<Library> declared,
        final Iterable<Library> executed,
        final Iterable<Library> sites,
        final String name
    ) {
        this.declared = declared;
        this.executed = executed;
        this.sites = sites;
        this.name = name;
    }

    @Override
    public String text() {
        final List<Library> all = StreamSupport.stream(this.sites.spliterator(), false)
            .collect(Collectors.toList());
        final Shares declarations = new Shares(this.declared);
        final Shares runs = new Shares(this.executed);
        final Map<String, String> numbers = new LinkedHashMap<>(0);
        final int limit = 5;
        numbers.put("sites-limit", String.valueOf(limit));
        numbers.put(
            "sites-static-mean",
            String.format(
                Locale.ROOT, "%.1f",
                all.stream().mapToDouble(lib -> lib.share("Static")).average().getAsDouble()
            )
        );
        numbers.put(
            "sites-unresolved-mean",
            String.format(
                Locale.ROOT, "%.1f",
                all.stream().mapToDouble(lib -> lib.share("Unresolved")).average().getAsDouble()
            )
        );
        numbers.put(
            "sites-unresolved-max",
            String.format(
                Locale.ROOT, "%.1f",
                all.stream().mapToDouble(lib -> lib.share("Unresolved")).max().getAsDouble()
            )
        );
        numbers.put(
            "sites-above-declared",
            String.valueOf(
                all.stream()
                    .filter(lib -> lib.share("Static") > declarations.share(lib.name(), "Static"))
                    .count()
            )
        );
        numbers.put(
            "sites-covered",
            String.valueOf(all.stream().filter(lib -> lib.share("Unresolved") < limit).count())
        );
        numbers.put(
            "sites-covered-above",
            String.valueOf(
                all.stream()
                    .filter(lib -> lib.share("Unresolved") < limit)
                    .filter(lib -> lib.share("Static") > declarations.share(lib.name(), "Static"))
                    .count()
            )
        );
        numbers.put(
            "sites-covered-busy",
            String.valueOf(
                all.stream()
                    .filter(lib -> lib.share("Unresolved") < limit)
                    .filter(
                        lib -> runs.share(lib.name(), "Static")
                            > declarations.share(lib.name(), "Static")
                    )
                    .count()
            )
        );
        numbers.put(
            "sites-covered-cover",
            String.valueOf(
                all.stream()
                    .filter(lib -> lib.share("Unresolved") < limit)
                    .filter(
                        lib -> runs.share(lib.name(), "Static")
                            > declarations.share(lib.name(), "Static")
                    )
                    .filter(lib -> lib.share("Static") >= runs.share(lib.name(), "Static"))
                    .count()
            )
        );
        numbers.put(
            "sites-covered-between",
            String.valueOf(
                all.stream()
                    .filter(lib -> lib.share("Unresolved") < limit)
                    .filter(lib -> lib.share("Static") > declarations.share(lib.name(), "Static"))
                    .filter(lib -> lib.share("Static") < runs.share(lib.name(), "Static"))
                    .count()
            )
        );
        final Function<Double, String> brief = value -> String.format(Locale.ROOT, "%.1f", value);
        all.stream()
            .filter(lib -> lib.share("Unresolved") < limit)
            .filter(lib -> lib.share("Static") > declarations.share(lib.name(), "Static"))
            .filter(lib -> lib.share("Static") < runs.share(lib.name(), "Static"))
            .max(Comparator.comparingDouble(lib -> lib.share("Static") - declarations.share(lib.name(), "Static")))
            .ifPresent(
                lib -> {
                    numbers.put("sites-between-name", lib.name());
                    numbers.put("sites-between-declared", brief.apply(declarations.share(lib.name(), "Static")));
                    numbers.put("sites-between-sites", brief.apply(lib.share("Static")));
                    numbers.put("sites-between-executed", brief.apply(runs.share(lib.name(), "Static")));
                }
            );
        all.stream()
            .filter(lib -> lib.share("Static") > 0)
            .filter(lib -> runs.share(lib.name(), "Static") > declarations.share(lib.name(), "Static"))
            .max(Comparator.comparingDouble(lib -> runs.share(lib.name(), "Static") / lib.share("Static")))
            .ifPresent(
                lib -> {
                    numbers.put("sites-far-name", lib.name());
                    numbers.put("sites-far-sites", brief.apply(lib.share("Static")));
                    numbers.put("sites-far-executed", brief.apply(runs.share(lib.name(), "Static")));
                    numbers.put("sites-far-unresolved", brief.apply(lib.share("Unresolved")));
                }
            );
        all.forEach(
            lib -> numbers.put(
                String.format(
                    "sites-%s-static",
                    lib.name().toLowerCase(Locale.ROOT).replace(' ', '-')
                ),
                String.format(Locale.ROOT, "%.1f", lib.share("Static"))
            )
        );
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' in the call sites CSV", this.name)
            );
        }
        return String.format("%s%%%n", numbers.get(this.name));
    }
}
