package agent;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.InvocationTargetException;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.LongUnaryOperator;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;

/**
 * A fixture program, probed and loaded under a random name of its own,
 * so that the sites and the methods of one test never mix with those of another.
 */
final class Probed implements LongUnaryOperator {

    private final Class<? extends LongUnaryOperator> origin;

    private final Function<ClassVisitor, ClassVisitor> probe;

    private final String name;

    Probed(final Class<? extends LongUnaryOperator> origin) {
        this(origin, visitor -> new ProbedClass(visitor, Tally.sites()));
    }

    Probed(final Class<? extends LongUnaryOperator> origin, final Function<ClassVisitor, ClassVisitor> probe) {
        this(origin, probe, String.format("agent/probed/P%s", UUID.randomUUID().toString().replace("-", "")));
    }

    private Probed(
        final Class<? extends LongUnaryOperator> origin,
        final Function<ClassVisitor, ClassVisitor> probe,
        final String name
    ) {
        this.origin = origin;
        this.probe = probe;
        this.name = name;
    }

    String caller() {
        return this.name.replace('/', '.');
    }

    @Override
    public long applyAsLong(final long count) {
        final byte[] bytes;
        try (InputStream input = this.origin.getResourceAsStream(
            String.format("/%s.class", this.origin.getName().replace('.', '/'))
        )) {
            final ClassWriter renamed = new ClassWriter(0);
            new ClassReader(input).accept(
                new ClassRemapper(
                    renamed,
                    new SimpleRemapper(this.origin.getName().replace('.', '/'), this.name)
                ),
                0
            );
            final ClassReader reader = new ClassReader(renamed.toByteArray());
            final ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            reader.accept(this.probe.apply(writer), ClassReader.EXPAND_FRAMES);
            bytes = writer.toByteArray();
        } catch (final IOException ex) {
            throw new UncheckedIOException(ex);
        }
        try {
            return new ClassLoader(Probed.class.getClassLoader()) {
                Class<?> define() {
                    return this.defineClass(Probed.this.caller(), bytes, 0, bytes.length);
                }
            }.define()
                .asSubclass(LongUnaryOperator.class)
                .getConstructor()
                .newInstance()
                .applyAsLong(count);
        } catch (final InstantiationException | IllegalAccessException
            | InvocationTargetException | NoSuchMethodException ex) {
            throw new IllegalStateException(String.format("Cannot run probed '%s'", this.caller()), ex);
        }
    }
}
