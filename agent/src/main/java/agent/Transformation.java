package agent;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;

/**
 * The transformation that probes every class which the JVM loads outside the JDK: it
 * leaves alone the classes of the bootstrap and the platform loaders, the classes that the
 * JVM redefines, and the hidden classes that have no name, and reports every class it fails
 * to probe without stopping the program.
 */
final class Transformation implements ClassFileTransformer {

    private final Sites sites;

    Transformation(final Sites sites) {
        this.sites = sites;
    }

    @Override
    public byte[] transform(
        final ClassLoader loader,
        final String name,
        final Class<?> redefined,
        final ProtectionDomain domain,
        final byte[] bytes
    ) {
        byte[] result = null;
        if (loader != null && loader != ClassLoader.getPlatformClassLoader()
            && name != null && redefined == null) {
            try {
                final ClassReader reader = new ClassReader(bytes);
                final ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                reader.accept(new ProbedClass(writer, this.sites), ClassReader.EXPAND_FRAMES);
                result = writer.toByteArray();
            } catch (final RuntimeException ex) {
                System.err.printf("The agent cannot probe the class '%s': %s%n", name, ex);
            }
        }
        return result;
    }
}
