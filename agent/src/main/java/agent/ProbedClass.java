package agent;

import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * A class whose methods carry a probe at every call site and every allocation site.
 */
final class ProbedClass extends ClassVisitor {

    private final Sites sites;

    private String name;

    ProbedClass(final ClassVisitor visitor, final Sites sites) {
        super(Opcodes.ASM9, visitor);
        this.sites = sites;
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
            result = new ProbedMethod(
                visitor, access, descriptor, this.sites,
                String.format("%s,%s%s", this.name, method, descriptor)
            );
        }
        return result;
    }
}
