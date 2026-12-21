package filter.statistics;

import filter.runs.Run;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * A probed run whose sites CSV holds some rows under the header that the agent writes,
 * written into a temporary directory, as a fixture for the tests of the disposable CSV.
 */
final class ProbedRun {

    private final Path dir;

    private final String[] lines;

    ProbedRun(final Path dir, final String... lines) {
        this.dir = dir;
        this.lines = lines.clone();
    }

    Run run() throws IOException {
        Files.write(
            this.dir.resolve("probed-1.sites.csv"),
            Arrays.stream(this.lines)
                .map(line -> String.format("%s%n", line))
                .collect(Collectors.joining("", String.format("site,kind,caller,method,owner,name,descriptor,receiver,target,calls%n"), ""))
                .getBytes(StandardCharsets.UTF_8)
        );
        return new Run(this.dir, "probed-1");
    }
}
