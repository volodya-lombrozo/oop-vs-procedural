package filter.statistics;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Optional;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.logging.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/**
 * The classes, with the bytecode of their methods, that the JARs of a library and of its
 * dependencies hold, and, after them, the JDK that runs the filter, through its platform class
 * loader rather than the classpath of the filter itself, each read once, so that an analysis
 * can follow a call into the body of its callee. A class that none of them holds is missing,
 * and a warning names it once.
 */
final class Classpath {

    private final Map<String, JarEntry> entries;

    private final Map<String, JarFile> owners;

    private final Map<String, Optional<ClassNode>> nodes;

    Classpath(
        final Map<String, JarEntry> entries,
        final Map<String, JarFile> owners,
        final Map<String, Optional<ClassNode>> nodes
    ) {
        this.entries = entries;
        this.owners = owners;
        this.nodes = nodes;
    }

    Optional<ClassNode> node(final String name) {
        if (!this.nodes.containsKey(name)) {
            final Optional<ClassNode> node = this.read(name);
            if (!node.isPresent()) {
                Logger.getLogger(Classpath.class.getName()).warning(
                    () -> String.format(
                        "No JAR of the library, of its dependencies, or of the JDK holds the class %s, so the sites whose object reaches it stay unresolved",
                        name
                    )
                );
            }
            this.nodes.put(name, node);
        }
        return this.nodes.get(name);
    }

    private Optional<ClassNode> read(final String name) {
        try (InputStream input = this.input(name)) {
            Optional<ClassNode> node = Optional.empty();
            if (input != null) {
                final ClassNode found = new ClassNode();
                new ClassReader(input).accept(found, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                node = Optional.of(found);
            }
            return node;
        } catch (final IOException ex) {
            throw new UncheckedIOException(String.format("Cannot read the class '%s'", name), ex);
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
