package filter;

import filter.claim.Claim;
import filter.csv.CSVLocal;
import filter.statistics.StatisticsCaseCallSites;
import filter.statistics.StatisticsCaseDeclarations;
import filter.statistics.StatisticsCaseWithModifiers;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * One library observed in the profiles: its title, the profile that holds its executed calls,
 * its sources, and the packages that belong to it, which claim its calls in that profile.
 */
final class Framework implements Claim {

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

    @Override
    public String kind() {
        return "library";
    }

    @Override
    public String profile() {
        return this.profile;
    }

    @Override
    public boolean covers(final String method) {
        return Arrays.stream(this.filters).anyMatch(method::startsWith);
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
