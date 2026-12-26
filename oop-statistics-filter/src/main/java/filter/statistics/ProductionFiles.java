package filter.statistics;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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
 * module or source set that holds documentation snippets, benchmarks, samples, tests, test
 * kits, test fixtures, or build logic under a name that avoids those words, whether the library
 * publishes it or not. Each such name is a path of one or more directories, such as
 * buildSrc or src/it, which skips a file when its directories hold them in a row. Only the
 * directories above the last src/main/java on the path of a file count, so that a package
 * of the library, such as one named after examples, stays in; a path without src/main/java
 * counts all its directories. Below the last src/main/java, it also leaves out a hand-made
 * list of top-level packages that hold documentation snippets, such as examples, while a
 * package of the same name deeper in the library stays in. The files come in the
 * order of their paths, so that every walk over the same sources gives the same sequence.
 */
final class ProductionFiles implements Iterable<Path> {

    private final Path sources;

    private final List<String> paths;

    private final List<String> packages;

    ProductionFiles(final Path sources) {
        this(
            sources,
            Arrays.asList(
                "log4j-perf", "http-server-tck", "spring-boot-docs", "framework-docs", "buildSrc", "documentation",
                "local-build-plugins", "performance", "tck-runner", "samples", "log4j-samples",
                "log4j-spring-cloud-config-samples", "dropwizard-e2e", "src/it", "generator",
                "src/tools/org/h2/build", "src/tools/org/h2/jcr", "src/jcstress", "metrics-jcstress",
                "apps/showcase", "apps/rest-showcase", "java/build", "ci/images/releasescripts", "webapps/docs"
            ),
            Arrays.asList("examples", "docoverride")
        );
    }

    ProductionFiles(final Path sources, final String... paths) {
        this(sources, Arrays.asList(paths), Collections.emptyList());
    }

    ProductionFiles(final Path sources, final List<String> paths, final List<String> packages) {
        this.sources = sources;
        this.paths = Collections.unmodifiableList(new ArrayList<>(paths));
        this.packages = Collections.unmodifiableList(new ArrayList<>(packages));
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
        return dirs == null || this.kept(
            StreamSupport.stream(dirs.spliterator(), false).map(Path::toString).collect(Collectors.toList())
        );
    }

    private boolean kept(final List<String> names) {
        final int root = Collections.lastIndexOfSubList(names, Arrays.asList("src", "main", "java"));
        return this.module(names.subList(0, root < 0 ? names.size() : root))
            && (root < 0 || this.pkg(names.subList(root + 3, names.size())));
    }

    private boolean module(final List<String> names) {
        return names.stream()
            .noneMatch(dir -> dir.toLowerCase(Locale.ROOT).matches(".*(test|bench|jmh|demo|example).*"))
            && this.paths.stream().noneMatch(
                path -> Collections.indexOfSubList(names, Arrays.asList(path.split("/"))) >= 0
            );
    }

    private boolean pkg(final List<String> names) {
        return this.packages.stream().noneMatch(
            name -> Collections.indexOfSubList(names, Arrays.asList(name.split("\\."))) == 0
        );
    }
}
