package agent;

import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/**
 * A method that passes its own number to the tally before its first instruction,
 * so that the tally counts every entry into it, whoever calls it and however.
 */
final class CountedMethod extends MethodVisitor {

    private final int number;

    CountedMethod(final MethodVisitor visitor, final int number) {
        super(Opcodes.ASM9, visitor);
        this.number = number;
    }

    @Override
    public void visitCode() {
        super.visitCode();
        super.visitLdcInsn(this.number);
        super.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(Tally.class), "entry", "(I)V", false);
    }
}
