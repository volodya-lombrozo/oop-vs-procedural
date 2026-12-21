package filter.statistics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * All methods compiled into the JARs of a library, each under the text with which the agent
 * names it in a profile, with its kind.
 * The same method compiled into two JARs must have the same kind in both.
 * A multi-release JAR gives the classes for the release of Java that runs the filter,
 * which is the release that ran the profiles.
 */
final class CompiledMethods {

    private final Iterable<Path> jars;

    private final int release;

    CompiledMethods(final Iterable<Path> jars) {
        this(jars, Runtime.version().feature());
    }

    CompiledMethods(final Iterable<Path> jars, final int release) {
        this.jars = jars;
        this.release = release;
    }

    Map<String, Modifiers> methods() {
        final Map<String, Modifiers> all = new HashMap<>(0);
        for (final Path jar : this.jars) {
            try (JarFile file = new JarFile(jar.toFile())) {
                for (final JarEntry entry : new ClassEntries(file, this.release).all()) {
                    final ClassNode node = new ClassNode();
                    try (InputStream input = file.getInputStream(entry)) {
                        new ClassReader(input).accept(
                            node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES
                        );
                    }
                    for (final MethodNode method : node.methods) {
                        final CompiledMethod compiled = new CompiledMethod(
                            node.name, method.access, method.name, method.desc
                        );
                        all.merge(
                            compiled.signature(),
                            compiled.modifiers(),
                            (first, second) -> {
                                if (!first.equals(second)) {
                                    throw new IllegalStateException(
                                        String.format("Two JARs compile the method %s with different kinds", compiled.signature())
                                    );
                                }
                                return first;
                            }
                        );
                    }
                }
            } catch (final IOException ex) {
                throw new IllegalStateException(String.format("Cannot read the classes of '%s'", jar), ex);
            }
        }
        return all;
    }
}
