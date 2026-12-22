package filter.statistics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A directory of Java sources that holds one file under its relative path, written into
 * a temporary directory, as a fixture for the tests that read the sources of a library.
 */
final class SourceTree {

    private final Path dir;

    private final String file;

    private final String source;

    SourceTree(final Path dir, final String file, final String source) {
        this.dir = dir;
        this.file = file;
        this.source = source;
    }

    Path path() throws IOException {
        final Path root = Files.createTempDirectory(this.dir, "sources");
        final Path target = root.resolve("src/main/java").resolve(this.file);
        Files.createDirectories(target.getParent());
        Files.write(target, this.source.getBytes(StandardCharsets.UTF_8));
        return root;
    }
}
