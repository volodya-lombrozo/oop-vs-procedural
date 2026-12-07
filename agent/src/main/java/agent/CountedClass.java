package agent;

import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * A class whose methods count every entry into them, each in a counter of its own,
 * except the abstract and native methods, which have no code to count in.
 */
final class CountedClass extends ClassVisitor {

    private final Entries entries;

    private String name;

    CountedClass(final ClassVisitor visitor, final Entries entries) {
        super(Opcodes.ASM9, visitor);
        this.entries = entries;
        this.name = "";
    }

    @Override
    public void visit(
        final int version,
        final int access,
        final String type,
        final String signature,
        final String parent,
        final String[] interfaces
    ) {
        this.name = type.replace('/', '.');
        super.visit(version, access, type, signature, parent, interfaces);
    }

    @Override
    public MethodVisitor visitMethod(
        final int access,
        final String method,
        final String descriptor,
        final String signature,
        final String[] exceptions
    ) {
        final MethodVisitor visitor = super.visitMethod(access, method, descriptor, signature, exceptions);
        MethodVisitor result = visitor;
        if (visitor != null && (access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0) {
            result = new CountedMethod(
                visitor, this.entries.add(String.format("%s,%s,%s", this.name, method, descriptor))
            );
        }
        return result;
    }
}
