package filter;

import filter.program.Program;
import filter.runs.Allocation;
import filter.runs.Run;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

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

    StatisticsCase allocation(final Path runs) {
        final Path dir = runs.resolve(this.frameworks[0].program());
        return new Allocation(this.code, new Run(dir, "plain"), new Run(dir, "noescape"), new Run(dir, "probed"));
    }

    List<Run> runs(final Path runs, final int traces) {
        final Path dir = runs.resolve(this.frameworks[0].program());
        return Stream.concat(
            Stream.of("plain", "noescape", "probed"),
            IntStream.rangeClosed(1, traces).mapToObj(trace -> String.format("traced-%d", trace))
        ).map(mode -> new Run(dir, mode)).collect(Collectors.toList());
    }

    Stream<Framework> frameworks() {
        return Arrays.stream(this.frameworks);
    }
}
