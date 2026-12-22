package example;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Command line entry that turns the allocations of the motivating example into one LaTeX
 * fragment of the paper, found by its name.
 */
public final class Paper {

    public static void main(final String... args) throws IOException {
        final Properties allocations = new Properties();
        try (Reader reader = Files.newBufferedReader(Paths.get(args[1]), StandardCharsets.UTF_8)) {
            allocations.load(reader);
        }
        Files.write(
            Paths.get(args[2]),
            new Fragment(allocations, args[0]).text().getBytes(StandardCharsets.UTF_8)
        );
    }
}
