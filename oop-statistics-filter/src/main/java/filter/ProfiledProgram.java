package filter;

import filter.program.Program;
import filter.runs.Allocation;
import filter.runs.Removal;
import filter.runs.Run;
import filter.runs.Series;
import filter.statistics.Site;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * A program that we profiled, with the libraries whose calls we analyzed in its profile,
 * so that the paper names exactly the libraries and versions that the filter parses.
 */
final class ProfiledProgram implements Program {

    private final String code;

    private final String description;

    private final Framework[] frameworks;

    ProfiledProgram(final String code, final String description, final Framework... frameworks) {
        this.code = code;
        this.description = description;
        this.frameworks = frameworks.clone();
    }

    @Override
    public String code() {
        return this.code;
    }

    @Override
    public String description() {
        return this.description;
    }

    @Override
    public List<String> libraries() {
        return this.frameworks().map(Framework::title).collect(Collectors.toList());
    }

    StatisticsCase allocation(final Path runs, final int repeats) {
        final Path dir = runs.resolve(this.frameworks[0].program());
        return new Allocation(
            this.code,
            new Removal("", new Series(dir, "plain", repeats), new Series(dir, "noescape", repeats)),
            new Removal("Graal ", new Series(dir, "graal", repeats), new Series(dir, "graal-noescape", repeats)),
            new Series(dir, "probed", repeats)
        );
    }

    List<Run> runs(final Path runs, final int repeats) {
        final Path dir = runs.resolve(this.frameworks[0].program());
        return Stream.of("plain", "noescape", "graal", "graal-noescape", "probed", "traced")
            .flatMap(mode -> StreamSupport.stream(new Series(dir, mode, repeats).spliterator(), false))
            .collect(Collectors.toList());
    }

    String directory() {
        return this.frameworks[0].program();
    }

    List<Site> cases(final Path runs, final int repeats) {
        return this.frameworks()
            .flatMap(framework -> StreamSupport.stream(framework.cases(runs, repeats).spliterator(), false))
            .collect(Collectors.toList());
    }

    Stream<Framework> frameworks() {
        return Arrays.stream(this.frameworks);
    }
}
