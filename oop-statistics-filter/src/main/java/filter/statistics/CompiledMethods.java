package filter.statistics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * All methods compiled into the JARs of a library, each under the text with which YourKit
 * names it in a profile, with the kinds of every method that YourKit names so.
 * A method comes before the bridges that share its text, since a bridge calls its method
 * every time it runs, so the busiest row with that text in a profile is the method itself.
 * Different methods whose texts coincide, because their parameter types share simple names,
 * are ambiguous.
 * A multi-release JAR gives the classes for the release of Java that ran the profiles.
 */
final class CompiledMethods {

    private static final Pattern VERSIONED = Pattern.compile("META-INF/versions/(\\d+)/(.+)");

    private final Iterable<Path> jars;

    private final int release;

    CompiledMethods(final Iterable<Path> jars) {
        this(jars, 17);
    }

    CompiledMethods(final Iterable<Path> jars, final int release) {
        this.jars = jars;
        this.release = release;
    }

    Map<String, List<Modifiers>> methods() {
        final Map<String, List<Modifiers>> all = new HashMap<>(0);
        for (final Path jar : this.jars) {
            try (JarFile file = new JarFile(jar.toFile())) {
                for (final JarEntry entry : this.classes(file)) {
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
                        all.computeIfAbsent(compiled.signature(), text -> new ArrayList<>(1))
                            .add(compiled.modifiers());
                    }
                }
            } catch (final IOException ex) {
                throw new IllegalStateException(String.format("Cannot read the classes of '%s'", jar), ex);
            }
        }
        return all.entrySet().stream().collect(
            Collectors.toMap(
                Map.Entry::getKey,
                entry -> {
                    final List<Modifiers> ranked;
                    if (entry.getValue().stream().filter(kind -> !kind.isSynthetic()).distinct().count() > 1) {
                        ranked = Collections.singletonList(new Modifiers(Modifier.AMBIGUOUS));
                    } else {
                        ranked = entry.getValue().stream()
                            .sorted(Comparator.comparing(Modifiers::isSynthetic))
                            .collect(Collectors.toList());
                    }
                    return ranked;
                }
            )
        );
    }

    private Collection<JarEntry> classes(final JarFile file) throws IOException {
        final boolean multi = file.getManifest() != null
            && "true".equalsIgnoreCase(file.getManifest().getMainAttributes().getValue("Multi-Release"));
        final Map<String, JarEntry> classes = new HashMap<>(0);
        final Map<String, Integer> versions = new HashMap<>(0);
        for (final JarEntry entry : Collections.list(file.entries())) {
            final Matcher versioned = CompiledMethods.VERSIONED.matcher(entry.getName());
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
