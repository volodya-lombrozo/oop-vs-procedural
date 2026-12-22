package filter.statistics;

import filter.CSV;
import filter.StatisticsCase;
import filter.claim.Names;
import filter.csv.CSVCell;
import filter.workload.Profile;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * One row of the selfless CSV: the title of a library, the instance methods with a body that
 * its classes compile, counted by what their bytecode tells about their need for an object,
 * next to the methods of its classes that no production source declares, and, for one traced
 * run, all executed calls of the library next to the calls that reached its selfless methods
 * and its unresolved ones.
 *
 * <p>The share of selfless declarations, and of unresolved ones, is taken among the instance
 * methods with a body of the classes that a production source declares, and the share of
 * selfless calls, and of unresolved ones, among all calls of the library that the run counted,
 * constructors, methods that no JAR compiles, and methods of classes that no production source
 * declares included, as the libraries CSV counts them.
 * The declarations are the same in every run, so they repeat in every row of a library.</p>
 */
public final class StatisticsCaseSelfless implements StatisticsCase {

    private final String title;

    private final CSV run;

    private final Map<String, Selflessness> methods;

    private final String[] filters;

    public StatisticsCaseSelfless(
        final String title,
        final CSV run,
        final Map<String, Selflessness> methods,
        final String... filters
    ) {
        this.title = title;
        this.run = run;
        this.methods = methods;
        this.filters = filters.clone();
    }

    @Override
    public List<CSVCell> cells() {
        final Map<String, Long> calls = new Profile(this.run).counts().entrySet().stream()
            .filter(entry -> new Names(this.filters).covers(entry.getKey()))
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        final long total = calls.values().stream().mapToLong(Long::longValue).sum();
        final long executed = this.executed(calls, Selflessness.SELFLESS);
        final long unresolved = this.executed(calls, Selflessness.UNRESOLVED);
        final long instance = this.methods.size() - this.declared(Selflessness.UNSOURCED);
        return Arrays.asList(
            new CSVCell("Application", this.title),
            new CSVCell("Declared Instance", instance),
            new CSVCell("Declared Bound", this.declared(Selflessness.BOUND)),
            new CSVCell("Declared Overriding", this.declared(Selflessness.OVERRIDING)),
            new CSVCell("Declared Overridden", this.declared(Selflessness.OVERRIDDEN)),
            new CSVCell("Declared Hook", this.declared(Selflessness.HOOK)),
            new CSVCell("Declared Inner", this.declared(Selflessness.INNER)),
            new CSVCell("Declared Unresolved", this.declared(Selflessness.UNRESOLVED)),
            new CSVCell("Declared Selfless", this.declared(Selflessness.SELFLESS)),
            new CSVCell("Declared Unsourced", this.declared(Selflessness.UNSOURCED)),
            new CSVCell("Total", total),
            new CSVCell("Executed Selfless", executed),
            new CSVCell("Executed Unresolved", unresolved),
            new CSVCell(
                "Declared Selfless, %",
                this.percent(this.declared(Selflessness.SELFLESS), instance)
            ),
            new CSVCell("Executed Selfless, %", this.percent(executed, total)),
            new CSVCell(
                "Declared Unresolved, %",
                this.percent(this.declared(Selflessness.UNRESOLVED), instance)
            ),
            new CSVCell("Executed Unresolved, %", this.percent(unresolved, total))
        );
    }

    private long declared(final Selflessness label) {
        return this.methods.values().stream().filter(label::equals).count();
    }

    private long executed(final Map<String, Long> calls, final Selflessness label) {
        return calls.entrySet().stream()
            .filter(entry -> label.equals(this.methods.get(entry.getKey())))
            .mapToLong(Map.Entry::getValue)
            .sum();
    }

    private String percent(final long part, final long whole) {
        return String.format(Locale.ROOT, "%.4f", 100.0 * part / Math.max(whole, 1L));
    }
}
