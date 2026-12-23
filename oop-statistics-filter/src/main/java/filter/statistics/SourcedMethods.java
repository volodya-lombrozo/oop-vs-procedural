package filter.statistics;

import filter.Application;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/**
 * The instance methods with a body that the classes of a library compile, labelled as their
 * bytecode tells, except that every method of a class that no production source of the library
 * declares is unsourced, so that the methods count the same code as the declarations that the
 * sources give.
 *
 * <p>A class has a production source when its package, as a path, followed by the source file
 * that its class file names, is the tail of the path of a production Java file of the checkout,
 * as a nested class names the file of its outer class. A class file that names no source file,
 * as the classes of some multi-release JARs do, stands for the file named after its top-level
 * class, the part of its simple name before the first dollar sign, so that a bean definition of
 * Micronaut, whose simple name starts with a dollar sign, finds no file. A class that a tool
 * generated at build time, such as the logger classes of JBoss Logging, the parsers of JavaCC,
 * the messages of Kafka, or the proxies of HikariCP, has no such file, and neither has a class
 * that the build copied from another project, a class written in another language, such as
 * Kotlin, or a class whose file lies in a directory that the production files leave out, such
 * as one named after examples. The labels of the other methods come from all classes, the
 * unsourced ones included, since a generated class may still override a method that a developer
 * wrote.</p>
 *
 * <p>A library whose production sources declare none of its classes, as a checkout that is
 * missing or of another release would, is rejected, since it would leave no method to count.</p>
 */
public final class SourcedMethods {

    private final SelflessMethods origin;

    private final Iterable<Path> jars;

    private final Application sources;

    public SourcedMethods(final SelflessMethods origin, final Iterable<Path> jars, final Application sources) {
        this.origin = origin;
        this.jars = jars;
        this.sources = sources;
    }

    public Map<String, Selflessness> methods() {
        final Set<String> sourced = this.sourced();
        final Map<String, Selflessness> all = new HashMap<>(this.origin.methods());
        all.replaceAll(
            (signature, label) -> {
                final Selflessness found;
                if (sourced.contains(
                    signature.substring(0, signature.lastIndexOf('.', signature.indexOf('('))).replace('.', '/')
                )) {
                    found = label;
                } else {
                    found = Selflessness.UNSOURCED;
                }
                return found;
            }
        );
        return all;
    }

    private Set<String> sourced() {
        final Set<String> tails = new SourceIndex(this.sources.path()).tails();
        final Set<String> seen = new HashSet<>(0);
        final Set<String> sourced = new HashSet<>(0);
        for (final Path jar : this.jars) {
            try (JarFile file = new JarFile(jar.toFile())) {
                for (final JarEntry entry : new ClassEntries(file, Runtime.version().feature()).all()) {
                    final String name = entry.getName().replaceFirst("^META-INF/versions/\\d+/", "")
                        .replaceFirst("\\.class$", "");
                    if (seen.add(name)) {
                        final ClassNode node = new ClassNode();
                        try (InputStream input = file.getInputStream(entry)) {
                            new ClassReader(input).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES);
                        }
                        final String pkg = name.substring(0, name.lastIndexOf('/') + 1);
                        if (tails.contains(
                            String.format(
                                "%s%s",
                                pkg,
                                Optional.ofNullable(node.sourceFile).orElseGet(
                                    () -> String.format("%s.java", name.substring(pkg.length()).split("\\$", -1)[0])
                                )
                            )
                        )) {
                            sourced.add(name);
                        }
                    }
                }
            } catch (final IOException ex) {
                throw new UncheckedIOException(String.format("Cannot read the classes of the JAR '%s'", jar), ex);
            }
        }
        if (!seen.isEmpty() && sourced.isEmpty()) {
            throw new IllegalStateException(
                String.format(
                    "None of the %d classes in the JARs of the library has a production source in '%s'",
                    seen.size(), this.sources.path()
                )
            );
        }
        return sourced;
    }

}
