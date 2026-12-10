package filter;

import filter.maven.MavenJars;
import filter.statistics.StatisticsCaseCallSites;
import filter.statistics.StatisticsCaseDeclarations;
import filter.statistics.StatisticsCaseWithModifiers;
import java.nio.file.Path;
import java.util.Collections;

/**
 * One release of a library: its source code, where developers declare and call methods,
 * the JARs built from it, which ran in the profiled program, and the JARs of its
 * dependencies, which tell the types that its source code names but does not declare.
 */
final class Release {

    private final Application sources;

    private final Iterable<Path> jars;

    private final Iterable<Path> dependencies;

    Release(final Application sources, final MavenJars jars) {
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

    StatisticsCase calls(final String title, final CSV csv, final String... filters) {
        return new StatisticsCaseWithModifiers(title, csv, this.jars, filters);
    }

    StatisticsCase declarations(final String title, final String... filters) {
        return new StatisticsCaseDeclarations(title, this.sources, filters);
    }

    StatisticsCase sites(final String title, final String... filters) {
        return new StatisticsCaseCallSites(title, this.sources, this.dependencies, filters);
    }
}
