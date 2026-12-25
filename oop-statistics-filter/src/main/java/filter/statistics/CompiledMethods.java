package filter.statistics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * All methods compiled into the JARs of a library, each under the text with which the agent
 * names it in a profile, with its kind.
 * A method of a class that no production source of the library declares, as
 * {@link UnsourcedClasses} tells, keeps its kind and is also unsourced.
 * The same method compiled into two JARs must have the same kind in both.
 * A multi-release JAR gives the classes for the release of Java that runs the filter,
 * which is the release that ran the profiles.
 */
public final class CompiledMethods {

    private final Iterable<Path> jars;

    private final Set<String> unsourced;

    private final int release;

    public CompiledMethods(final Iterable<Path> jars, final Set<String> unsourced) {
        this(jars, unsourced, Runtime.version().feature());
    }

    CompiledMethods(final Iterable<Path> jars) {
        this(jars, Collections.emptySet());
    }

    CompiledMethods(final Iterable<Path> jars, final int release) {
        this(jars, Collections.emptySet(), release);
    }

    private CompiledMethods(final Iterable<Path> jars, final Set<String> unsourced, final int release) {
        this.jars = jars;
        this.unsourced = unsourced;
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
                            this.modifiers(compiled),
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

    private Modifiers modifiers(final CompiledMethod method) {
        final Modifiers modifiers;
        if (this.unsourced.contains(new Owner(method.signature()).name())) {
            modifiers = new Modifiers(method.modifiers(), Modifier.UNSOURCED);
        } else {
            modifiers = method.modifiers();
        }
        return modifiers;
    }
}
