package filter.statistics;

import filter.Application;
import filter.StatisticsCase;
import filter.csv.CSVCell;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * One row of the call sites CSV: the title of a library followed by the counts of calls
 * that its production sources make, by the kind of their targets.
 */
public final class StatisticsCaseCallSites implements StatisticsCase {

    private final String title;

    private final Application project;

    private final String[] filters;

    public StatisticsCaseCallSites(
        final String title,
        final Application project,
        final String... filters
    ) {
        this.title = title;
        this.project = project;
        this.filters = filters;
    }

    @Override
    public List<CSVCell> cells() {
        return Stream.concat(
            Stream.of(new CSVCell("Application", this.title)),
            new StatisticsCallSites(this.project.path(), this.filters).cells().stream()
        ).collect(Collectors.toList());
    }
}
