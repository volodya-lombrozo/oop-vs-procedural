package filter.statistics;

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

/**
 * A JAR that holds the classes compiled from one Java source file against the classes of
 * some other JARs, or with other options of the compiler, written into a temporary directory,
 * as a fixture for the bytecode tests.
 */
final class CompiledJar {

    private final Path dir;

    private final String name;

    private final String source;

    private final String[] options;

    CompiledJar(final Path dir, final String name, final String source) {
        this(dir, name, source, Collections.emptyList());
    }

    CompiledJar(final Path dir, final String name, final String source, final List<Path> classpath) {
        this(
            dir, name, source, "--release", "17", "-cp",
            classpath.stream().map(Path::toString).collect(Collectors.joining(File.pathSeparator))
        );
    }

    CompiledJar(final Path dir, final String name, final String source, final String... options) {
        this.dir = dir;
        this.name = name;
        this.source = source;
        this.options = options.clone();
    }

    Path path() throws IOException {
        final Path classes = Files.createTempDirectory(this.dir, "classes");
        final StringWriter errors = new StringWriter();
        final List<JavaFileObject> units = Collections.singletonList(
            new SimpleJavaFileObject(
                URI.create(String.format("string:///%s.java", this.name)),
                JavaFileObject.Kind.SOURCE
            ) {
                @Override
                public CharSequence getCharContent(final boolean ignore) {
                    return CompiledJar.this.source;
                }
            }
        );
        if (!ToolProvider.getSystemJavaCompiler().getTask(
            errors, null, null,
            Stream.concat(Stream.of("-d", classes.toString()), Arrays.stream(this.options))
                .collect(Collectors.toList()),
            null, units
        ).call()) {
            throw new IllegalStateException(String.format("Cannot compile '%s': %s", this.name, errors));
        }
        final Path jar = Files.createTempFile(this.dir, "lib", ".jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar));
            Stream<Path> files = Files.walk(classes)) {
            for (final Path file : files.filter(Files::isRegularFile).collect(Collectors.toList())) {
                out.putNextEntry(new JarEntry(classes.relativize(file).toString().replace('\\', '/')));
                out.write(Files.readAllBytes(file));
                out.closeEntry();
            }
        }
        return jar;
    }
}
