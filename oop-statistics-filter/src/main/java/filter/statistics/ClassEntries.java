package filter.statistics;

import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The class files of one JAR that a JVM of one release of Java would load, one for each
 * class: a multi-release JAR gives the newest version of a class that the release allows,
 * and module descriptors and other files under META-INF stay out.
 */
final class ClassEntries {

    private static final Pattern VERSIONED = Pattern.compile("META-INF/versions/(\\d+)/(.+)");

    private final JarFile file;

    private final int release;

    ClassEntries(final JarFile file, final int release) {
        this.file = file;
        this.release = release;
    }

    Collection<JarEntry> all() throws IOException {
        final boolean multi = this.file.getManifest() != null
            && "true".equalsIgnoreCase(this.file.getManifest().getMainAttributes().getValue("Multi-Release"));
        final Map<String, JarEntry> classes = new HashMap<>(0);
        final Map<String, Integer> versions = new HashMap<>(0);
        for (final JarEntry entry : Collections.list(this.file.entries())) {
            final Matcher versioned = ClassEntries.VERSIONED.matcher(entry.getName());
            if (!entry.getName().endsWith(".class") || entry.getName().endsWith("module-info.class")) {
                continue;
            }
            if (versioned.matches()) {
                final int version = Integer.parseInt(versioned.group(1));
                if (multi && version <= this.release
                    && version > versions.getOrDefault(versioned.group(2), 0)) {
                    classes.put(versioned.group(2), entry);
                    versions.put(versioned.group(2), version);
                }
            } else if (!entry.getName().startsWith("META-INF/")) {
                classes.putIfAbsent(entry.getName(), entry);
                versions.putIfAbsent(entry.getName(), 0);
            }
        }
        return classes.values();
    }
}
