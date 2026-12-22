package filter.statistics;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * The production source files of one library, each under every tail of its relative path,
 * such as {@code org/x/Foo.java}, so that the package and the source file that a class names
 * find its file wherever the build of the library keeps its sources. When two files share a
 * tail, the first of them in the order of their paths keeps it.
 */
final class SourceIndex {

    private final Path sources;

    SourceIndex(final Path sources) {
        this.sources = sources;
    }

    Map<String, Path> files() {
        final Map<String, Path> files = new LinkedHashMap<>(0);
        for (final Path file : new ProductionFiles(this.sources)) {
            final String path = StreamSupport.stream(this.sources.relativize(file).spliterator(), false)
                .map(Path::toString)
                .collect(Collectors.joining("/"));
            for (int slash = path.indexOf('/'); slash >= 0; slash = path.indexOf('/', slash + 1)) {
                files.putIfAbsent(path.substring(slash + 1), file);
            }
            files.putIfAbsent(path, file);
        }
        return files;
    }
}
