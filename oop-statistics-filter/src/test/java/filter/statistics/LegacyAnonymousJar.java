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
 * A JAR, written into a temporary directory, that holds one anonymous class as a compiler
 * before Java 9 wrote it in a static method, with major version 52 and the static flag in its
 * own entry of the inner classes attribute, and with one instance method that never loads
 * this, as a fixture for the bytecode tests.
 */
final class LegacyAnonymousJar {

    private final Path dir;

    private final String name;

    private final String method;

    LegacyAnonymousJar(final Path dir, final String name, final String method) {
        this.dir = dir;
        this.name = name;
        this.method = method;
    }

    Path path() throws IOException {
        final ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V1_8, Opcodes.ACC_FINAL | Opcodes.ACC_SUPER, this.name, null, "java/lang/Object", null);
        writer.visitInnerClass(this.name, null, null, Opcodes.ACC_STATIC | Opcodes.ACC_FINAL);
        final MethodVisitor init = writer.visitMethod(0, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        final MethodVisitor body = writer.visitMethod(0, this.method, "(I)I", null, null);
        body.visitCode();
        body.visitVarInsn(Opcodes.ILOAD, 1);
        body.visitInsn(Opcodes.ICONST_3);
        body.visitInsn(Opcodes.IMUL);
        body.visitInsn(Opcodes.IRETURN);
        body.visitMaxs(0, 0);
        body.visitEnd();
        writer.visitEnd();
        final Path jar = Files.createTempFile(this.dir, "legacy", ".jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry(String.format("%s.class", this.name)));
            out.write(writer.toByteArray());
            out.closeEntry();
        }
        return jar;
    }
}
