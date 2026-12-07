package filter;

import filter.statistics.StatisticsCaseCallSites;
import filter.statistics.StatisticsCaseDeclarations;
import filter.statistics.StatisticsCaseWithModifiers;
import java.nio.file.Path;

/**
 * One release of a library: its source code, where developers declare and call methods,
 * and the JARs built from it, which ran in the profiled program.
 */
final class Release {

    private final Application sources;

    private final Iterable<Path> jars;

    Release(final Application sources, final Iterable<Path> jars) {
        this.sources = sources;
        this.jars = jars;
    }

    StatisticsCase calls(final String title, final CSV csv, final String... filters) {
        return new StatisticsCaseWithModifiers(title, csv, this.jars, filters);
    }

    StatisticsCase declarations(final String title, final String... filters) {
        return new StatisticsCaseDeclarations(title, this.sources, filters);
    }

    StatisticsCase sites(final String title, final String... filters) {
        return new StatisticsCaseCallSites(title, this.sources, filters);
    }
}
