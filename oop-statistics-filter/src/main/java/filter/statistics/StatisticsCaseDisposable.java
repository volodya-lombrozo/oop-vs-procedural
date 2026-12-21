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
import java.util.stream.Collectors;

/**
 * One row of the disposable CSV: the title of a library, the allocation sites that its
 * classes compile, counted by what their bytecode tells about the object they create, and,
 * for one probed run, all allocations of the library next to the allocations of its
 * disposable sites, of its chained sites, of the sites whose constructor or call the analysis
 * cannot follow, and of the sites that the bytecode does not tell.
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

    private final String[] filters;

    public StatisticsCaseDisposable(
        final String title,
        final Run run,
        final Map<String, ProbedBody> sites,
        final String... filters
    ) {
        this.title = title;
        this.run = run;
        this.sites = sites;
        this.filters = filters.clone();
    }

    @Override
    public List<CSVCell> cells() {
        final List<Map.Entry<Optional<Disposal>, Long>> rows = this.rows();
        final long total = rows.stream().mapToLong(Map.Entry::getValue).sum();
        final long declared = this.sites.values().stream().mapToLong(ProbedBody::allocations).sum();
        final long disposable = this.executed(rows, Optional.of(Disposal.DISPOSABLE));
        final long chained = this.executed(rows, Optional.of(Disposal.CHAINED));
        final long unresolved = this.executed(rows, Optional.of(Disposal.UNRESOLVED));
        final long unmatched = this.executed(rows, Optional.empty());
        return Arrays.asList(
            new CSVCell("Application", this.title),
            new CSVCell("Declared Sites", declared),
            new CSVCell("Declared Disposable", this.declared(Disposal.DISPOSABLE)),
            new CSVCell("Declared Chained", this.declared(Disposal.CHAINED)),
            new CSVCell("Declared Unresolved", this.declared(Disposal.UNRESOLVED)),
            new CSVCell("Total", total),
            new CSVCell("Executed Disposable", disposable),
            new CSVCell("Executed Chained", chained),
            new CSVCell("Executed Unresolved", unresolved),
            new CSVCell("Executed Unmatched", unmatched),
            new CSVCell("Unmatched Sites", rows.stream().filter(row -> !row.getKey().isPresent()).count()),
            new CSVCell("Declared Disposable, %", this.percent(this.declared(Disposal.DISPOSABLE), declared)),
            new CSVCell("Executed Disposable, %", this.percent(disposable, total)),
            new CSVCell("Executed Chained, %", this.percent(chained, total)),
            new CSVCell("Executed Unresolved, %", this.percent(unresolved, total)),
            new CSVCell("Executed Unmatched, %", this.percent(unmatched, total))
        );
    }

    private List<Map.Entry<Optional<Disposal>, Long>> rows() {
        return this.run.sites().stream()
            .filter(row -> new Names(this.filters).covers(row.get("caller")))
            .collect(Collectors.groupingBy(row -> String.format("%s,%s", row.get("caller"), row.get("method"))))
            .entrySet().stream()
            .flatMap(
                body -> body.getValue().stream()
                    .filter(row -> "new".equals(row.get("kind")))
                    .map(
                        row -> new AbstractMap.SimpleImmutableEntry<>(
                            Optional.ofNullable(this.sites.get(body.getKey()))
                                .flatMap(probed -> probed.label(row, body.getValue())),
                            Long.parseLong(row.get("calls"))
                        )
                    )
            )
            .collect(Collectors.toList());
    }

    private long executed(final List<Map.Entry<Optional<Disposal>, Long>> rows, final Optional<Disposal> label) {
        return rows.stream().filter(row -> row.getKey().equals(label)).mapToLong(Map.Entry::getValue).sum();
    }

    private long declared(final Disposal label) {
        return this.sites.values().stream().mapToLong(body -> body.count(label)).sum();
    }

    private String percent(final long part, final long whole) {
        return String.format(Locale.ROOT, "%.4f", 100.0 * part / Math.max(whole, 1L));
    }
}
