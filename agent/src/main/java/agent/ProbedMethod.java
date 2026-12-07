package agent;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.GeneratorAdapter;
import org.objectweb.asm.commons.Method;

/**
 * A method with a probe at every call site and every allocation site.
 * Before a call that dispatches on its receiver, the probe moves the arguments aside into
 * local variables of their own, passes a copy of the receiver to the tally, and puts the
 * arguments back; before any other call, and right after an allocation, it passes only the
 * number of the site.
 * The local variables that hold arguments are reused by type and position, and every stack
 * map frame marks them as unused, since no value in them lives past one call.
 */
final class ProbedMethod extends GeneratorAdapter {

    private static final Type TALLY = Type.getType(Tally.class);

    private final Sites sites;

    private final String location;

    private final Map<String, Integer> spills;

    ProbedMethod(
        final MethodVisitor visitor,
        final int access,
        final String descriptor,
        final Sites sites,
        final String location
    ) {
        super(Opcodes.ASM9, visitor, access, "", descriptor);
        this.sites = sites;
        this.location = location;
        this.spills = new HashMap<>(0);
    }

    @Override
    public void visitMethodInsn(
        final int opcode,
        final String owner,
        final String method,
        final String descriptor,
        final boolean face
    ) {
        if (opcode == Opcodes.INVOKEVIRTUAL || opcode == Opcodes.INVOKEINTERFACE) {
            final Type[] args = Type.getArgumentTypes(descriptor);
            final int[] locals = new int[args.length];
            for (int idx = args.length - 1; idx >= 0; --idx) {
                locals[idx] = this.spill(args[idx], idx);
                this.storeLocal(locals[idx], args[idx]);
            }
            this.dup();
            this.push(this.site(opcode == Opcodes.INVOKEVIRTUAL ? "virtual" : "interface", owner, method, descriptor));
            this.invokeStatic(ProbedMethod.TALLY, new Method("receiver", "(Ljava/lang/Object;I)V"));
            for (int idx = 0; idx < args.length; ++idx) {
                this.loadLocal(locals[idx], args[idx]);
            }
        } else if (opcode == Opcodes.INVOKESTATIC || opcode == Opcodes.INVOKESPECIAL) {
            this.push(this.site(opcode == Opcodes.INVOKESTATIC ? "static" : "special", owner, method, descriptor));
            this.invokeStatic(ProbedMethod.TALLY, new Method("call", "(I)V"));
        }
        super.visitMethodInsn(opcode, owner, method, descriptor, face);
    }

    @Override
    public void visitTypeInsn(final int opcode, final String type) {
        super.visitTypeInsn(opcode, type);
        if (opcode == Opcodes.NEW) {
            this.push(this.sites.add(String.format("new,%s,%s,,", this.location, type.replace('/', '.')), ""));
            this.invokeStatic(ProbedMethod.TALLY, new Method("call", "(I)V"));
        }
    }

    @Override
    protected void updateNewLocals(final Object[] locals) {
        Arrays.fill(locals, Opcodes.TOP);
    }

    private int site(final String kind, final String owner, final String method, final String descriptor) {
        return this.sites.add(
            String.format("%s,%s,%s,%s,%s", kind, this.location, owner.replace('/', '.'), method, descriptor),
            method + descriptor
        );
    }

    private int spill(final Type type, final int position) {
        return this.spills.computeIfAbsent(
            String.format("%s#%d", type.getDescriptor(), position),
            key -> this.newLocal(type)
        );
    }
}
