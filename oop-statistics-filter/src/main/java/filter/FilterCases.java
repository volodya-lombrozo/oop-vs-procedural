package filter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Command line entry that draws the cases of the classification of what objects do from the
 * allocation sites that the probed runs of every program saw, as many runs as the build asked
 * for, with the seed and the number of cases that it gives, and writes them into a JSON file.
 */
public final class FilterCases {

    public static void main(final String[] args) throws IOException {
        final Path runs = Paths.get(args[0]);
        final int repeats = Integer.parseInt(args[1]);
        Files.write(
            Paths.get(args[4]),
            new Cases(
                new Programs(),
                program -> program.cases(runs, repeats),
                Long.parseLong(args[2]),
                Integer.parseInt(args[3])
            ).json().getBytes(StandardCharsets.UTF_8)
        );
    }
}
