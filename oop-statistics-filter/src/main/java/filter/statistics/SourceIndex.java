package filter.statistics;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * The production source files of one library, each under every tail of its relative path,
 * such as {@code org/x/Foo.java}, so that the package and the source file that a class names
 * find its file wherever the build of the library keeps its sources. A tail that more than
 * one file holds, such as the same package in two modules, names none of them, since nothing
 * tells which of them a class was compiled from.
 */
final class SourceIndex {

    private final Path sources;

    SourceIndex(final Path sources) {
        this.sources = sources;
    }

    Map<String, Path> files() {
        final Map<String, Path> files = new LinkedHashMap<>(0);
        final Set<String> shared = new HashSet<>(0);
        for (final Path file : new ProductionFiles(this.sources)) {
            final String path = StreamSupport.stream(this.sources.relativize(file).spliterator(), false)
                .map(Path::toString)
                .collect(Collectors.joining("/"));
            for (int slash = path.indexOf('/'); slash >= 0; slash = path.indexOf('/', slash + 1)) {
                this.index(files, shared, path.substring(slash + 1), file);
            }
            this.index(files, shared, path, file);
        }
        return files;
    }

    private void index(final Map<String, Path> files, final Set<String> shared, final String tail, final Path file) {
        if (files.containsKey(tail)) {
            files.remove(tail);
            shared.add(tail);
        } else if (!shared.contains(tail)) {
            files.put(tail, file);
        }
    }
}
