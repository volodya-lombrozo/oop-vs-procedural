package filter.statistics;

import filter.StatisticsCase;
import filter.claim.Names;
import filter.csv.CSVCell;
import filter.runs.Run;
import java.util.AbstractMap;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVRecord;

/**
 * One row of the disposable CSV: the title of a library, the allocation sites that its
 * classes compile, counted by what their bytecode tells about the object they create, and,
 * for one probed run, all allocations of the library next to the allocations of its
 * disposable sites, of its chained sites, of the sites whose constructor or call the analysis
 * cannot follow, and of the sites that the bytecode does not tell.
 *
 * <p>The disposable sites are also counted apart, declared and executed, when the class that
 * they allocate belongs to the library by its filters, the same names that tell its callers,
 * so that a site of the library that creates an object of the JDK or of a dependency, such as
 * a defensive copy in a {@code java.util.HashSet}, leaves this narrower count. The authors of
 * the library could not have made the methods of such a class static. Both a site of the
 * bytecode and a row of the probed run name the class they allocate, so every disposable site
 * falls on one side or the other.</p>
 *
 * <p>The sites of the classes that no production source of the library declares, as
 * {@link UnsourcedClasses} tells, and the allocations that the run made at them, also count
 * apart as unsourced, by the class that holds the site, not by the class that it allocates.
 * They keep their labels and stay among all sites and all allocations, so the unsourced ones
 * are a part of the others. A row of a class that no JAR holds is never unsourced.</p>
 *
 * <p>A row of the probed run names an allocation site by the class and the method that hold
 * it and by the class that it allocates, so the rows of one method body are matched with the
 * sites of that body in the bytecode, as {@link ProbedBody} explains. A row stays unmatched
 * when the body allocates its class at several sites whose labels differ and no other row of
 * the body tells which of them ran, or when no JAR of the library compiles the body, such as
 * for a class that a framework generates at runtime. The shares are taken among all
 * allocations of the library that the run counted, the unmatched ones included, and the
 * unmatched rows are counted too. The declarations are the same in every run, so they repeat in
 * every row of a library.</p>
 */
public final class StatisticsCaseDisposable implements StatisticsCase {

    private final String title;

    private final Run run;

    private final Map<String, ProbedBody> sites;

    private final Set<String> unsourced;

    private final String[] filters;

    public StatisticsCaseDisposable(
        final String title,
        final Run run,
        final Map<String, ProbedBody> sites,
        final Set<String> unsourced,
        final String... filters
    ) {
        this.title = title;
        this.run = run;
        this.sites = sites;
        this.unsourced = unsourced;
        this.filters = filters.clone();
    }

    @Override
    public List<CSVCell> cells() {
        final Names names = new Names(this.filters);
        final List<Map.Entry<Optional<Disposal>, CSVRecord>> rows = this.rows(names);
        final long total = rows.stream().mapToLong(row -> Long.parseLong(row.getValue().get("calls"))).sum();
        final long declared = this.sites.values().stream().mapToLong(ProbedBody::allocations).sum();
        final long disposable = this.executed(rows, Optional.of(Disposal.DISPOSABLE));
        final long owned = this.declared(Disposal.DISPOSABLE, names);
        final long own = this.executed(rows, Optional.of(Disposal.DISPOSABLE), row -> names.covers(row.get("owner")));
        final long chained = this.executed(rows, Optional.of(Disposal.CHAINED));
        final long unresolved = this.executed(rows, Optional.of(Disposal.UNRESOLVED));
        final long unmatched = this.executed(rows, Optional.empty());
        final long foreign = rows.stream()
            .filter(row -> this.unsourced.contains(row.getValue().get("caller")))
            .mapToLong(row -> Long.parseLong(row.getValue().get("calls")))
            .sum();
        return Arrays.asList(
            new CSVCell("Application", this.title),
            new CSVCell("Declared Sites", declared),
            new CSVCell("Declared Disposable", this.declared(Disposal.DISPOSABLE)),
            new CSVCell("Declared Own Disposable", owned),
            new CSVCell("Declared Chained", this.declared(Disposal.CHAINED)),
            new CSVCell("Declared Unresolved", this.declared(Disposal.UNRESOLVED)),
            new CSVCell(
                "Declared Unsourced",
                this.sites.entrySet().stream()
                    .filter(entry -> this.unsourced.contains(entry.getKey().substring(0, entry.getKey().indexOf(','))))
                    .mapToLong(entry -> entry.getValue().allocations())
                    .sum()
            ),
            new CSVCell("Total", total),
            new CSVCell("Executed Disposable", disposable),
            new CSVCell("Executed Own Disposable", own),
            new CSVCell("Executed Chained", chained),
            new CSVCell("Executed Unresolved", unresolved),
            new CSVCell("Executed Unmatched", unmatched),
            new CSVCell("Executed Unsourced", foreign),
            new CSVCell("Unmatched Sites", rows.stream().filter(row -> !row.getKey().isPresent()).count()),
            new CSVCell("Declared Disposable, %", this.percent(this.declared(Disposal.DISPOSABLE), declared)),
            new CSVCell("Declared Own Disposable, %", this.percent(owned, declared)),
            new CSVCell("Executed Disposable, %", this.percent(disposable, total)),
            new CSVCell("Executed Own Disposable, %", this.percent(own, total)),
            new CSVCell("Executed Chained, %", this.percent(chained, total)),
            new CSVCell("Executed Unresolved, %", this.percent(unresolved, total)),
            new CSVCell("Executed Unmatched, %", this.percent(unmatched, total)),
            new CSVCell("Executed Unsourced, %", this.percent(foreign, total))
        );
    }

    private List<Map.Entry<Optional<Disposal>, CSVRecord>> rows(final Names names) {
        return this.run.sites().stream()
            .filter(row -> names.covers(row.get("caller")))
            .collect(Collectors.groupingBy(row -> String.format("%s,%s", row.get("caller"), row.get("method"))))
            .entrySet().stream()
            .flatMap(
                body -> body.getValue().stream()
                    .filter(row -> "new".equals(row.get("kind")))
                    .map(
                        row -> new AbstractMap.SimpleImmutableEntry<>(
                            Optional.ofNullable(this.sites.get(body.getKey()))
                                .flatMap(probed -> probed.label(row, body.getValue())),
                            row
                        )
                    )
            )
            .collect(Collectors.toList());
    }

    private long executed(final List<Map.Entry<Optional<Disposal>, CSVRecord>> rows, final Optional<Disposal> label) {
        return this.executed(rows, label, row -> true);
    }

    private long executed(
        final List<Map.Entry<Optional<Disposal>, CSVRecord>> rows,
        final Optional<Disposal> label,
        final Predicate<CSVRecord> kept
    ) {
        return rows.stream()
            .filter(row -> row.getKey().equals(label))
            .filter(row -> kept.test(row.getValue()))
            .mapToLong(row -> Long.parseLong(row.getValue().get("calls")))
            .sum();
    }

    private long declared(final Disposal label) {
        return this.sites.values().stream().mapToLong(body -> body.count(label)).sum();
    }

    private long declared(final Disposal label, final Names names) {
        return this.sites.values().stream().mapToLong(body -> body.count(label, names)).sum();
    }

    private String percent(final long part, final long whole) {
        return String.format(Locale.ROOT, "%.4f", 100.0 * part / Math.max(whole, 1L));
    }
}
