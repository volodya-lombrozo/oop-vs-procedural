package filter.statistics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * The instructions of one method body that tell whether the method needs its object:
 * whether it loads local variable zero, which holds this in an instance method, and which
 * methods it invokes, each named by its owner, its name, and its descriptor, so that a bridge
 * shows which method of its class it stands for.
 */
final class Instructions extends MethodVisitor {

    private final List<String> calls;

    private final List<Boolean> loads;

    Instructions() {
        this(new ArrayList<>(0), new ArrayList<>(0));
    }

    private Instructions(final List<String> calls, final List<Boolean> loads) {
        super(Opcodes.ASM9);
        this.calls = calls;
        this.loads = loads;
    }

    @Override
    public void visitVarInsn(final int opcode, final int index) {
        if (opcode == Opcodes.ALOAD && index == 0) {
            this.loads.add(true);
        }
    }

    @Override
    public void visitMethodInsn(
        final int opcode,
        final String owner,
        final String name,
        final String descriptor,
        final boolean itf
    ) {
        this.calls.add(String.format("%s.%s%s", owner, name, descriptor));
    }

    boolean self() {
        return !this.loads.isEmpty();
    }

    List<String> invoked() {
        return Collections.unmodifiableList(this.calls);
    }
}
