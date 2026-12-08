package filter.statistics;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Java source files of one library that belong to its production code, which leaves out
 * every directory named after tests, benchmarks, demos, or examples. The files come in the
 * order of their paths, so that every walk over the same sources gives the same sequence.
 */
final class ProductionFiles implements Iterable<Path> {

    private final Path sources;

    ProductionFiles(final Path sources) {
        this.sources = sources;
    }

    @Override
    public Iterator<Path> iterator() {
        try (Stream<Path> files = Files.walk(this.sources)) {
            return files
                .filter(Files::isRegularFile)
                .filter(path -> path.toString().endsWith(".java"))
                .filter(this::production)
                .sorted()
                .collect(Collectors.toList())
                .iterator();
        } catch (final IOException ex) {
            throw new IllegalStateException(
                String.format("Cannot walk the sources in '%s'", this.sources), ex
            );
        }
    }

    private boolean production(final Path file) {
        final Path dirs = this.sources.relativize(file).getParent();
        return dirs == null || StreamSupport.stream(dirs.spliterator(), false)
            .map(dir -> dir.toString().toLowerCase(Locale.ROOT))
            .noneMatch(dir -> dir.matches(".*(test|bench|jmh|demo|example).*"));
    }
}
