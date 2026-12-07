package filter;

import filter.claim.Claim;
import filter.csv.CSVLocal;
import filter.runs.Dispatch;
import filter.runs.Run;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * One library observed in the profiles: its title, the profile that holds its executed calls,
 * the release that ran, and the packages that belong to it, which claim its calls in that
 * profile.
 */
final class Framework implements Claim {

    private final String title;

    private final String profile;

    private final Release release;

    private final String[] filters;

    Framework(
        final String title,
        final String profile,
        final Release release,
        final String... filters
    ) {
        this.title = title;
        this.profile = profile;
        this.release = release;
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
        return this.release.calls(this.title, new CSVLocal(profiles, this.profile), this.filters);
    }

    StatisticsCase declarations() {
        return this.release.declarations(this.title, this.filters);
    }

    StatisticsCase sites() {
        return this.release.sites(this.title, this.filters);
    }

    StatisticsCase dispatch(final Path runs) {
        return new Dispatch(this.title, new Run(runs.resolve(this.program()), "probed"), this.filters);
    }

    String program() {
        return this.profile.substring(0, this.profile.indexOf('/'));
    }
}
