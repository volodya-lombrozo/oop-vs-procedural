package filter;

import filter.csv.CSVLocal;
import filter.statistics.StatisticsCaseCallSites;
import filter.statistics.StatisticsCaseDeclarations;
import filter.statistics.StatisticsCaseWithModifiers;
import java.nio.file.Path;

/**
 * One library observed in the profiles: its title, the profile that holds its executed calls,
 * its sources, and the packages that belong to it.
 */
final class Framework {

    private final String title;

    private final String profile;

    private final Application project;

    private final String[] filters;

    Framework(
        final String title,
        final String profile,
        final Application project,
        final String... filters
    ) {
        this.title = title;
        this.profile = profile;
        this.project = project;
        this.filters = filters;
    }

    String title() {
        return this.title;
    }

    StatisticsCase calls(final Path profiles) {
        return new StatisticsCaseWithModifiers(
            this.title,
            new CSVLocal(profiles, this.profile),
            this.project,
            this.filters
        );
    }

    StatisticsCase declarations() {
        return new StatisticsCaseDeclarations(this.title, this.project, this.filters);
    }

    StatisticsCase sites() {
        return new StatisticsCaseCallSites(this.title, this.project, this.filters);
    }
}
