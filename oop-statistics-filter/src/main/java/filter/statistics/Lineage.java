package filter.statistics;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/**
 * The superclasses and superinterfaces of classes, at any depth, looked up in the JARs of a
 * library and of its dependencies first, and then in the JDK that runs the filter, so that
 * one can ask whether an object of one class is also an object of another. A class that none
 * of them holds has no known ancestors, so the search stops at its name, and every class
 * descends from Object.
 */
final class Lineage {

    private final Map<String, JarEntry> entries;

    private final Map<String, JarFile> owners;

    private final Map<String, List<String>> parents;

    Lineage(
        final Map<String, JarEntry> entries,
        final Map<String, JarFile> owners,
        final Map<String, List<String>> parents
    ) {
        this.entries = entries;
        this.owners = owners;
        this.parents = parents;
    }

    boolean descends(final String child, final String ancestor) {
        final Set<String> seen = new HashSet<>(0);
        final Deque<String> queue = new ArrayDeque<>(Collections.singletonList(child));
        boolean found = "java/lang/Object".equals(ancestor);
        while (!found && !queue.isEmpty()) {
            final String name = queue.poll();
            found = name.equals(ancestor);
            if (seen.add(name)) {
                queue.addAll(this.parents.computeIfAbsent(name, this::read));
            }
        }
        return found;
    }

    private List<String> read(final String name) {
        final List<String> found = new ArrayList<>(0);
        this.header(name).ifPresent(
            node -> {
                Optional.ofNullable(node.superName).ifPresent(found::add);
                found.addAll(node.interfaces);
            }
        );
        return found;
    }

    private Optional<ClassNode> header(final String name) {
        try (InputStream input = this.input(name)) {
            Optional<ClassNode> header = Optional.empty();
            if (input != null) {
                final ClassNode node = new ClassNode();
                new ClassReader(input).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                header = Optional.of(node);
            }
            return header;
        } catch (final IOException ex) {
            throw new UncheckedIOException(String.format("Cannot read the ancestors of the class '%s'", name), ex);
        }
    }

    private InputStream input(final String name) throws IOException {
        final InputStream input;
        if (this.entries.containsKey(name)) {
            input = this.owners.get(name).getInputStream(this.entries.get(name));
        } else {
            input = ClassLoader.getPlatformClassLoader().getResourceAsStream(String.format("%s.class", name));
        }
        return input;
    }
}
