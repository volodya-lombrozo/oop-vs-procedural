package filter.statistics;

import filter.CSV;
import filter.StatisticsCase;
import filter.claim.Names;
import filter.csv.CSVCell;
import filter.workload.Profile;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.ToString;

/**
 * Executed calls of one library in one run, each labelled with the kind of the method that it
 * reached, which the access flags in the JARs of the library tell.
 *
 * <p>A call that reached a method that a JAR compiles in a class that no production source of
 * the library declares, as {@link UnsourcedClasses} tells, also counts apart as unsourced. It
 * keeps its kind and stays among all calls, so the unsourced calls are a part of the others,
 * not a kind of their own. A call that matched no compiled method is never unsourced.</p>
 */
@ToString
public final class StatisticsCaseWithModifiers implements StatisticsCase {

    private final String title;

    private final CSV csv;

    private final Iterable<Path> jars;

    private final Set<String> unsourced;

    private final String[] filters;

    public StatisticsCaseWithModifiers(
        final String title,
        final CSV csv,
        final Iterable<Path> jars,
        final Set<String> unsourced,
        final String... filters
    ) {
        this.title = title;
        this.csv = csv;
        this.jars = jars;
        this.unsourced = unsourced;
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
            .filter(entry -> new Names(this.filters).covers(entry.getKey()))
            .forEach(
                entry -> {
                    final Modifiers modifiers;
                    if (!methods.containsKey(entry.getKey())) {
                        Logger.getLogger(StatisticsCaseWithModifiers.class.getName()).warning(
                            () -> String.format("No compiled method of %s matches %s", this.title, entry.getKey())
                        );
                        modifiers = new UnmatchedMethod(entry.getKey()).modifiers();
                    } else if (this.unsourced.contains(new Owner(entry.getKey()).name())) {
                        modifiers = new Modifiers(methods.get(entry.getKey()), Modifier.UNSOURCED);
                    } else {
                        modifiers = methods.get(entry.getKey());
                    }
                    stats.add(new MethodStatistics(entry.getValue(), modifiers));
                }
            );
        return stats;
    }
}
