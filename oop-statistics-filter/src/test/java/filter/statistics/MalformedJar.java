package filter.statistics;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * A JAR, written into a temporary directory, that holds one public final class with a default
 * constructor and one public method that takes nothing and returns an int, whose bytecode pops
 * a value off an empty operand stack, so that no data flow analysis can follow it, as a fixture
 * for the bytecode tests.
 */
final class MalformedJar {

    private final Path dir;

    private final String name;

    private final String method;

    MalformedJar(final Path dir, final String name, final String method) {
        this.dir = dir;
        this.name = name;
        this.method = method;
    }

    Path path() throws IOException {
        final ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER, this.name, null, "java/lang/Object", null);
        final MethodVisitor init = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(1, 1);
        init.visitEnd();
        final MethodVisitor broken = writer.visitMethod(Opcodes.ACC_PUBLIC, this.method, "()I", null, null);
        broken.visitCode();
        broken.visitInsn(Opcodes.POP);
        broken.visitInsn(Opcodes.ICONST_0);
        broken.visitInsn(Opcodes.IRETURN);
        broken.visitMaxs(1, 1);
        broken.visitEnd();
        writer.visitEnd();
        final Path jar = Files.createTempFile(this.dir, "malformed", ".jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry(String.format("%s.class", this.name)));
            out.write(writer.toByteArray());
            out.closeEntry();
        }
        return jar;
    }
}
