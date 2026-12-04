package filter.statistics;

import filter.Application;
import filter.StatisticsCase;
import filter.csv.CSVCell;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * One row of the declarations CSV: the title of a library followed by the counts of
 * methods and constructors that its production sources declare.
 */
public final class StatisticsCaseDeclarations implements StatisticsCase {

    private final String title;

    private final Application project;

    private final String[] filters;

    public StatisticsCaseDeclarations(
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
            new StatisticsDeclarations(this.project.path(), this.filters).cells().stream()
        ).collect(Collectors.toList());
    }
}
