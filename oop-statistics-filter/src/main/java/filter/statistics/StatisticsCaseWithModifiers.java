package filter.statistics;

import filter.CSV;
import filter.StatisticsCase;
import filter.csv.CSVCell;
import filter.csv.CSVRows;
import filter.csv.ParsedCSVRow;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.ToString;

/**
 * Executed calls of one library, each labelled with the kind of the method that it reached,
 * which the access flags in the JARs of the library tell.
 * Of several rows with the same text in the profile, the busiest is the method and the others
 * are its bridges.
 */
@ToString
public final class StatisticsCaseWithModifiers implements StatisticsCase {

    private final String title;

    private final CSV csv;

    private final Iterable<Path> jars;

    private final String[] filters;

    public StatisticsCaseWithModifiers(
        final String title,
        final CSV csv,
        final Iterable<Path> jars,
        final String... filters
    ) {
        this.title = title;
        this.csv = csv;
        this.jars = jars;
        this.filters = filters;
    }

    @Override
    public List<CSVCell> cells() {
        return Stream.concat(
            Stream.of(new CSVCell("Application", this.title)),
            this.statistics().cells().stream()
        ).collect(Collectors.toList());
    }

    private StatisticsWithModifiers statistics() {
        final Map<String, List<Modifiers>> methods = new CompiledMethods(this.jars).methods();
        final StatisticsWithModifiers stats = new StatisticsWithModifiers();
        new CSVRows(this.csv, this.filters).toSet().stream()
            .collect(Collectors.groupingBy(ParsedCSVRow::signature))
            .forEach(
                (signature, rows) -> {
                    if (!methods.containsKey(signature)) {
                        Logger.getLogger(StatisticsCaseWithModifiers.class.getName()).warning(
                            () -> String.format("No compiled method of %s matches %s", this.title, signature)
                        );
                    }
                    final List<Modifiers> kinds = methods.getOrDefault(
                        signature, Collections.singletonList(new Modifiers(Modifier.NOT_FOUND))
                    );
                    final List<ParsedCSVRow> busiest = rows.stream()
                        .sorted(Comparator.comparingLong(ParsedCSVRow::getCount).reversed())
                        .collect(Collectors.toList());
                    for (int idx = 0; idx < busiest.size(); ++idx) {
                        stats.add(
                            new MethodStatistics(
                                busiest.get(idx).getCount(),
                                kinds.get(Math.min(idx, kinds.size() - 1))
                            )
                        );
                    }
                }
            );
        return stats;
    }
}
