package filter.statistics;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.analysis.Interpreter;

/**
 * The places of one method body where the object in one of its parameters, which the data
 * flow analysis of ASM follows on every path through the body, goes beyond the body: the
 * instructions that leak it, and the calls that take it, each with the positions of the
 * operands that may hold it.
 *
 * <p>The object stays itself through loads and stores of local variables, copies on the stack,
 * and casts, and where two paths meet a value that may be the object on either of them may be
 * the object after them. A field or an array element that the body stores it into, a return, a
 * throw, and an invokedynamic that captures it, as a lambda or a bound method reference does,
 * leak it. The concatenation of strings, which an invokedynamic of the string concatenation
 * factory does since Java 9, only calls toString on it, so it counts as a call. Reading a field
 * of the object, storing into its fields, comparing it, checking its class, and locking it keep
 * it inside the body. A call that takes it, as its receiver or as an argument, keeps it inside
 * the body only if the callee does, which this class does not decide.</p>
 */
final class Flow extends Interpreter<Trace> {

    private final int slot;

    private final Set<AbstractInsnNode> leaks;

    private final Map<AbstractInsnNode, Set<Integer>> passed;

    private final Set<AbstractInsnNode> doubtful;

    Flow(final int slot) {
        this(slot, new HashSet<>(0), new HashMap<>(0), new HashSet<>(0));
    }

    private Flow(
        final int slot,
        final Set<AbstractInsnNode> leaks,
        final Map<AbstractInsnNode, Set<Integer>> passed,
        final Set<AbstractInsnNode> doubtful
    ) {
        super(Opcodes.ASM9);
        this.slot = slot;
        this.leaks = leaks;
        this.passed = passed;
        this.doubtful = doubtful;
    }

    @Override
    public Trace newValue(final Type type) {
        final Trace value;
        if (Type.VOID_TYPE.equals(type)) {
            value = null;
        } else if (type == null) {
            value = new Trace(1, false, true);
        } else {
            value = new Trace(type.getSize(), false, true);
        }
        return value;
    }

    @Override
    public Trace newParameterValue(final boolean instance, final int local, final Type type) {
        return new Trace(type.getSize(), local == this.slot, local != this.slot);
    }

    @Override
    public Trace newOperation(final AbstractInsnNode insn) {
        final int size;
        if (insn.getOpcode() == Opcodes.LCONST_0 || insn.getOpcode() == Opcodes.LCONST_1
            || insn.getOpcode() == Opcodes.DCONST_0 || insn.getOpcode() == Opcodes.DCONST_1) {
            size = 2;
        } else if (insn.getOpcode() == Opcodes.LDC) {
            size = this.wide(((LdcInsnNode) insn).cst);
        } else if (insn.getOpcode() == Opcodes.GETSTATIC) {
            size = Type.getType(((FieldInsnNode) insn).desc).getSize();
        } else {
            size = 1;
        }
        return new Trace(size, false, true);
    }

    @Override
    public Trace copyOperation(final AbstractInsnNode insn, final Trace value) {
        return value;
    }

    @Override
    public Trace unaryOperation(final AbstractInsnNode insn, final Trace value) {
        if (value.maybe() && (insn.getOpcode() == Opcodes.PUTSTATIC || insn.getOpcode() == Opcodes.ATHROW
            || insn.getOpcode() == Opcodes.ARETURN)) {
            this.leaks.add(insn);
        }
        final Trace result;
        if (insn.getOpcode() == Opcodes.CHECKCAST) {
            result = value;
        } else if (insn.getOpcode() == Opcodes.GETFIELD) {
            result = new Trace(Type.getType(((FieldInsnNode) insn).desc).getSize(), false, true);
        } else if (Arrays.asList(
            Opcodes.LNEG, Opcodes.DNEG, Opcodes.I2L, Opcodes.I2D, Opcodes.L2D, Opcodes.F2L, Opcodes.F2D, Opcodes.D2L
        ).contains(insn.getOpcode())) {
            result = new Trace(2, false, true);
        } else {
            result = new Trace(1, false, true);
        }
        return result;
    }

    @Override
    public Trace binaryOperation(final AbstractInsnNode insn, final Trace first, final Trace second) {
        if (insn.getOpcode() == Opcodes.PUTFIELD && second.maybe()) {
            this.leaks.add(insn);
        }
        final int size;
        if (Arrays.asList(
            Opcodes.LALOAD, Opcodes.DALOAD, Opcodes.LADD, Opcodes.DADD, Opcodes.LSUB, Opcodes.DSUB,
            Opcodes.LMUL, Opcodes.DMUL, Opcodes.LDIV, Opcodes.DDIV, Opcodes.LREM, Opcodes.DREM,
            Opcodes.LSHL, Opcodes.LSHR, Opcodes.LUSHR, Opcodes.LAND, Opcodes.LOR, Opcodes.LXOR
        ).contains(insn.getOpcode())) {
            size = 2;
        } else {
            size = 1;
        }
        return new Trace(size, false, true);
    }

    @Override
    public Trace ternaryOperation(
        final AbstractInsnNode insn,
        final Trace first,
        final Trace second,
        final Trace third
    ) {
        if (third.maybe()) {
            this.leaks.add(insn);
        }
        return new Trace(1, false, true);
    }

    @Override
    public Trace naryOperation(final AbstractInsnNode insn, final List<? extends Trace> values) {
        final Trace result;
        if (insn.getOpcode() == Opcodes.MULTIANEWARRAY) {
            result = new Trace(1, false, true);
        } else {
            for (int idx = 0; idx < values.size(); ++idx) {
                if (values.get(idx).maybe()) {
                    if (insn.getOpcode() == Opcodes.INVOKEDYNAMIC && !this.concatenation(insn)) {
                        this.leaks.add(insn);
                    } else {
                        this.passed.computeIfAbsent(insn, key -> new HashSet<>(1)).add(idx);
                    }
                }
            }
            if (insn.getOpcode() != Opcodes.INVOKESTATIC && insn.getOpcode() != Opcodes.INVOKEDYNAMIC
                && !values.get(0).surely()) {
                this.doubtful.add(insn);
            }
            final String desc;
            if (insn.getOpcode() == Opcodes.INVOKEDYNAMIC) {
                desc = ((InvokeDynamicInsnNode) insn).desc;
            } else {
                desc = ((MethodInsnNode) insn).desc;
            }
            result = this.newValue(Type.getReturnType(desc));
        }
        return result;
    }

    @Override
    public void returnOperation(final AbstractInsnNode insn, final Trace value, final Trace expected) {
        if (value.maybe()) {
            this.leaks.add(insn);
        }
    }

    @Override
    public Trace merge(final Trace first, final Trace second) {
        final Trace merged = first.merge(second);
        final Trace result;
        if (merged.equals(first)) {
            result = first;
        } else {
            result = merged;
        }
        return result;
    }

    boolean leaky() {
        return !this.leaks.isEmpty();
    }

    Map<AbstractInsnNode, Set<Integer>> calls() {
        return Collections.unmodifiableMap(this.passed);
    }

    boolean doubtful(final AbstractInsnNode insn) {
        return this.doubtful.contains(insn);
    }

    private boolean concatenation(final AbstractInsnNode insn) {
        return "java/lang/invoke/StringConcatFactory".equals(((InvokeDynamicInsnNode) insn).bsm.getOwner());
    }

    private int wide(final Object constant) {
        final int size;
        if (constant instanceof Long || constant instanceof Double) {
            size = 2;
        } else {
            size = 1;
        }
        return size;
    }
}
