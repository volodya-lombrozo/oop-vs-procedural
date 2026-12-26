package filter.statistics;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/**
 * The classes that the JARs of a library hold and that no production source of the library
 * declares, by their binary names, such as {@code com.zaxxer.hikari.pool.HikariProxyConnection},
 * so that every count of the library can tell the code that its developers wrote from the code
 * that a tool generated or the build copied.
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
 * as one named after examples. A class that no JAR holds, such as one that a program generates
 * while it runs, is not among them.</p>
 *
 * <p>JARs whose classes the production sources declare none of, as a checkout that is missing
 * or of another release would, are rejected, since every count of the library would then
 * rest on code that nobody wrote.</p>
 */
public final class UnsourcedClasses {

    private final Iterable<Path> jars;

    private final Path sources;

    public UnsourcedClasses(final Iterable<Path> jars, final Path sources) {
        this.jars = jars;
        this.sources = sources;
    }

    public Set<String> names() {
        final Set<String> tails = new SourceIndex(this.sources).tails();
        final Set<String> seen = new HashSet<>(0);
        final Set<String> unsourced = new HashSet<>(0);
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
                        if (!tails.contains(
                            String.format(
                                "%s%s",
                                pkg,
                                Optional.ofNullable(node.sourceFile).orElseGet(
                                    () -> String.format("%s.java", name.substring(pkg.length()).split("\\$", -1)[0])
                                )
                            )
                        )) {
                            unsourced.add(name.replace('/', '.'));
                        }
                    }
                }
            } catch (final IOException ex) {
                throw new UncheckedIOException(String.format("Cannot read the classes of the JAR '%s'", jar), ex);
            }
        }
        if (!seen.isEmpty() && unsourced.size() == seen.size()) {
            throw new IllegalStateException(
                String.format(
                    "None of the %d classes in the JARs of the library has a production source in '%s'",
                    seen.size(), this.sources
                )
            );
        }
        return unsourced;
    }
}
