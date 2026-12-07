package filter.statistics;

import filter.CSV;
import filter.StatisticsCase;
import filter.csv.CSVCell;
import filter.workload.Profile;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.ToString;

/**
 * Executed calls of one library in one run, each labelled with the kind of the method that it
 * reached, which the access flags in the JARs of the library tell.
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
        final Map<String, Modifiers> methods = new CompiledMethods(this.jars).methods();
        final StatisticsWithModifiers stats = new StatisticsWithModifiers();
        new Profile(this.csv).counts().entrySet().stream()
            .filter(entry -> Arrays.stream(this.filters).anyMatch(entry.getKey()::startsWith))
            .forEach(
                entry -> {
                    if (!methods.containsKey(entry.getKey())) {
                        Logger.getLogger(StatisticsCaseWithModifiers.class.getName()).warning(
                            () -> String.format("No compiled method of %s matches %s", this.title, entry.getKey())
                        );
                    }
                    stats.add(
                        new MethodStatistics(
                            entry.getValue(),
                            methods.getOrDefault(entry.getKey(), new Modifiers(Modifier.NOT_FOUND))
                        )
                    );
                }
            );
        return stats;
    }
}
