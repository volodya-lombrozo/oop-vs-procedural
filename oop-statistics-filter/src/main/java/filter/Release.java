package filter;

import filter.maven.Modules;
import filter.runs.Run;
import filter.statistics.Code;
import filter.statistics.DisposableSites;
import filter.statistics.ProbedSites;
import filter.statistics.ProbedBody;
import filter.statistics.StatisticsCaseCallSites;
import filter.statistics.StatisticsCaseDeclarations;
import filter.statistics.StatisticsCaseDisposable;
import filter.statistics.StatisticsCaseSelfless;
import filter.statistics.Selflessness;
import filter.statistics.SelflessMethods;
import filter.statistics.SourcedMethods;
import filter.statistics.StatisticsCaseWithModifiers;
import filter.statistics.UnsourcedClasses;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * One release of a library: its source code, where developers declare and call methods,
 * the JARs built from it, which ran in the profiled program, and the JARs of its
 * dependencies, which tell the types that its source code names but does not declare.
 */
final class Release {

    private final Application sources;

    private final Iterable<Path> jars;

    private final Iterable<Path> dependencies;

    Release(final Application sources, final Modules jars) {
        this(sources, jars, jars.dependencies());
    }

    Release(final Application sources, final Iterable<Path> jars) {
        this(sources, jars, Collections.emptyList());
    }

    Release(
        final Application sources,
        final Iterable<Path> jars,
        final Iterable<Path> dependencies
    ) {
        this.sources = sources;
        this.jars = jars;
        this.dependencies = dependencies;
    }

    Stream<StatisticsCase> calls(final String title, final Iterable<CSV> runs, final String... filters) {
        final Set<String> unsourced = new UnsourcedClasses(this.jars, this.sources.path()).names();
        return StreamSupport.stream(runs.spliterator(), false)
            .map(run -> new StatisticsCaseWithModifiers(title, run, this.jars, unsourced, filters));
    }

    StatisticsCase declarations(final String title, final String... filters) {
        return new StatisticsCaseDeclarations(title, this.sources, filters);
    }

    Stream<StatisticsCase> selfless(final String title, final Iterable<CSV> runs, final String... filters) {
        final Map<String, Selflessness> methods = new SourcedMethods(
            new SelflessMethods(this.jars, this.dependencies, filters), this.jars, this.sources
        ).methods();
        return StreamSupport.stream(runs.spliterator(), false)
            .map(run -> new StatisticsCaseSelfless(title, run, methods, filters));
    }

    Stream<StatisticsCase> disposable(final String title, final Iterable<Run> runs, final String... filters) {
        final Map<String, ProbedBody> sites = new DisposableSites(this.jars, this.dependencies, filters).sites();
        final Set<String> unsourced = new UnsourcedClasses(this.jars, this.sources.path()).names();
        return StreamSupport.stream(runs.spliterator(), false)
            .map(run -> new StatisticsCaseDisposable(title, run, sites, unsourced, filters));
    }

    ProbedSites cases(final String title, final Iterable<Run> runs, final String... filters) {
        return new ProbedSites(title, runs, new Code(this.jars, this.sources), filters);
    }

    StatisticsCase sites(final String title, final String... filters) {
        return new StatisticsCaseCallSites(title, this.sources, this.dependencies, filters);
    }
}
