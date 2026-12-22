package filter;

import filter.claim.Claim;
import filter.claim.Names;
import filter.runs.Dispatch;
import filter.runs.Series;
import filter.runs.Traces;
import filter.statistics.Site;
import java.nio.file.Path;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * One library observed in the profiles: its title, the program in whose runs it executed its
 * calls, the release that ran, and the packages and classes that belong to it, which claim
 * its calls in the profile of that program.
 */
final class Framework implements Claim {

    private final String title;

    private final String program;

    private final Release release;

    private final String[] filters;

    Framework(
        final String title,
        final String program,
        final Release release,
        final String... filters
    ) {
        this.title = title;
        this.program = program;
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
        return this.program;
    }

    @Override
    public boolean covers(final String method) {
        return new Names(this.filters).covers(method);
    }

    Stream<StatisticsCase> calls(final Path runs, final int count) {
        return StreamSupport.stream(new Traces(runs.resolve(this.program), count).spliterator(), false)
            .map(run -> this.release.calls(this.title, run, this.filters));
    }

    StatisticsCase declarations() {
        return this.release.declarations(this.title, this.filters);
    }

    Stream<StatisticsCase> selfless(final Path runs, final int count) {
        return this.release.selfless(this.title, new Traces(runs.resolve(this.program), count), this.filters);
    }

    Stream<StatisticsCase> disposable(final Path runs, final int count) {
        return this.release.disposable(this.title, new Series(runs.resolve(this.program), "probed", count), this.filters);
    }

    Iterable<Site> cases(final Path runs, final int count) {
        return this.release.cases(this.title, new Series(runs.resolve(this.program), "probed", count), this.filters);
    }

    StatisticsCase sites() {
        return this.release.sites(this.title, this.filters);
    }

    Stream<StatisticsCase> dispatch(final Path runs, final int count) {
        return StreamSupport.stream(new Series(runs.resolve(this.program), "probed", count).spliterator(), false)
            .map(run -> new Dispatch(this.title, run, this.filters));
    }

    String program() {
        return this.program;
    }
}
