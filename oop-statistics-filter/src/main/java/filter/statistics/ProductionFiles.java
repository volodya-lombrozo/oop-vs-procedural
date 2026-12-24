package filter.statistics;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Java source files of one library that belong to its production code, which leaves out
 * every module or source set named after tests, benchmarks, demos, or examples, and every
 * module that the library builds but does not ship in a JAR, such as the benchmarks of Log4j,
 * the test kit of Micronaut, the documentation snippets of Spring, and the Gradle build logic
 * in buildSrc, whose names avoid those words. Only the directories above the last
 * src/main/java on the path of a file count, so that a package of the library, such as one
 * named after examples, stays in; a path without src/main/java counts all its directories.
 * The files come in the order of their paths, so that every walk over the same sources gives
 * the same sequence.
 */
final class ProductionFiles implements Iterable<Path> {

    private final Path sources;

    private final List<String> modules;

    ProductionFiles(final Path sources) {
        this(sources, "log4j-perf", "http-server-tck", "spring-boot-docs", "framework-docs", "buildSrc");
    }

    ProductionFiles(final Path sources, final String... modules) {
        this.sources = sources;
        this.modules = Arrays.asList(modules.clone());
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
        return dirs == null || this.prefix(dirs).stream()
            .noneMatch(
                dir -> this.modules.contains(dir)
                    || dir.toLowerCase(Locale.ROOT).matches(".*(test|bench|jmh|demo|example).*")
            );
    }

    private List<String> prefix(final Path dirs) {
        final List<String> names = StreamSupport.stream(dirs.spliterator(), false)
            .map(Path::toString)
            .collect(Collectors.toList());
        final int root = Collections.lastIndexOfSubList(names, Arrays.asList("src", "main", "java"));
        return names.subList(0, root < 0 ? names.size() : root);
    }
}
