package filter.runs;

import filter.StatisticsCase;
import filter.claim.Names;
import filter.csv.CSVCell;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVRecord;

/**
 * One row of the dispatch CSV: the calls that the classes of one library made in the probed
 * run of its program, split by how the JVM binds them, and the calls that dispatch on their
 * receiver, split by how many receiver classes and how many target methods their sites saw,
 * followed by the objects that the library allocated per request.
 */
public final class Dispatch implements StatisticsCase {

    private final String title;

    private final Run run;

    private final String[] filters;

    public Dispatch(final String title, final Run run, final String... filters) {
        this.title = title;
        this.run = run;
        this.filters = filters.clone();
    }

    @Override
    public List<CSVCell> cells() {
        final List<CSVRecord> rows = this.run.sites().stream()
            .filter(row -> new Names(this.filters).covers(row.get("caller")))
            .collect(Collectors.toList());
        final long all = Dispatch.calls(rows, row -> !"new".equals(row.get("kind")));
        if (all == 0) {
            throw new IllegalStateException(
                String.format("The library %s made no calls in the probed run", this.title)
            );
        }
        final Map<String, List<CSVRecord>> sites = rows.stream()
            .filter(row -> "virtual".equals(row.get("kind")) || "interface".equals(row.get("kind")))
            .collect(Collectors.groupingBy(row -> row.get("site"), LinkedHashMap::new, Collectors.toList()));
        final long dispatched = Dispatch.dispatched(sites.values(), site -> true);
        return Arrays.asList(
            new CSVCell("Application", this.title),
            new CSVCell("Calls", all),
            new CSVCell("Static Calls, %", Dispatch.percent(Dispatch.calls(rows, row -> "static".equals(row.get("kind"))), all)),
            new CSVCell("Special Calls, %", Dispatch.percent(Dispatch.calls(rows, row -> "special".equals(row.get("kind"))), all)),
            new CSVCell("Dispatched Calls, %", Dispatch.percent(dispatched, all)),
            new CSVCell("One Receiver, %", Dispatch.percent(Dispatch.dispatched(sites.values(), site -> site.size() == 1), dispatched)),
            new CSVCell("Two Receivers, %", Dispatch.percent(Dispatch.dispatched(sites.values(), site -> site.size() == 2), dispatched)),
            new CSVCell("More Receivers, %", Dispatch.percent(Dispatch.dispatched(sites.values(), site -> site.size() > 2), dispatched)),
            new CSVCell("One Target, %", Dispatch.percent(Dispatch.dispatched(sites.values(), site -> Dispatch.targets(site) == 1), dispatched)),
            new CSVCell(
                "Megamorphic Calls, %",
                Dispatch.percent(
                    Dispatch.dispatched(sites.values(), site -> site.size() > 2 && Dispatch.targets(site) > 1),
                    all
                )
            ),
            new CSVCell(
                "Allocations per Request",
                Math.round((double) Dispatch.calls(rows, row -> "new".equals(row.get("kind"))) / this.run.requests())
            )
        );
    }

    private static long calls(final Collection<CSVRecord> rows, final Predicate<CSVRecord> kind) {
        return rows.stream().filter(kind).mapToLong(row -> Long.parseLong(row.get("calls"))).sum();
    }

    private static long dispatched(final Collection<List<CSVRecord>> sites, final Predicate<List<CSVRecord>> which) {
        return sites.stream().filter(which).mapToLong(site -> Dispatch.calls(site, row -> true)).sum();
    }

    private static long targets(final List<CSVRecord> site) {
        return site.stream().map(row -> row.get("target")).distinct().count();
    }

    private static String percent(final long part, final long whole) {
        double share = 0.0;
        if (whole > 0) {
            share = 100.0 * part / whole;
        }
        return String.format(Locale.ROOT, "%.4f", share);
    }
}
