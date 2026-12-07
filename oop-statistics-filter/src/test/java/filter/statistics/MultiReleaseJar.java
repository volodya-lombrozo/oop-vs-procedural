package filter.statistics;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

/**
 * A multi-release JAR, written into a temporary directory, that holds the classes of one JAR
 * as its base and the classes of another JAR for one later release of Java.
 */
final class MultiReleaseJar {

    private final Path dir;

    private final Path base;

    private final Path later;

    private final int release;

    MultiReleaseJar(final Path dir, final Path base, final Path later, final int release) {
        this.dir = dir;
        this.base = base;
        this.later = later;
        this.release = release;
    }

    Path path() throws IOException {
        final Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.getMainAttributes().put(new Attributes.Name("Multi-Release"), "true");
        final Path jar = Files.createTempFile(this.dir, "multi", ".jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar), manifest);
            JarFile first = new JarFile(this.base.toFile());
            JarFile second = new JarFile(this.later.toFile())) {
            for (final JarEntry entry : Collections.list(first.entries())) {
                out.putNextEntry(new JarEntry(entry.getName()));
                out.write(MultiReleaseJar.bytes(first, entry));
                out.closeEntry();
            }
            for (final JarEntry entry : Collections.list(second.entries())) {
                out.putNextEntry(
                    new JarEntry(String.format("META-INF/versions/%d/%s", this.release, entry.getName()))
                );
                out.write(MultiReleaseJar.bytes(second, entry));
                out.closeEntry();
            }
        }
        return jar;
    }

    private static byte[] bytes(final JarFile jar, final JarEntry entry) throws IOException {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream input = jar.getInputStream(entry)) {
            final byte[] buffer = new byte[8192];
            int read = input.read(buffer);
            while (read >= 0) {
                out.write(buffer, 0, read);
                read = input.read(buffer);
            }
        }
        return out.toByteArray();
    }
}
