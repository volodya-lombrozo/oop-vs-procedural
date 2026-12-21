package filter.statistics;

import java.util.AbstractMap;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * The instructions of one method body that take the object of each of its allocation sites
 * from the operand stack, each with the position of the operand that held the object, as the
 * data flow analysis of ASM finds them on every path through the method.
 *
 * <p>A value on the stack remembers the instructions that may have pushed it, and a copy of a
 * value on the stack, which the compiler makes with a dup or a swap, remembers the same
 * instructions, so that the object of a site stays its own until an instruction takes it.
 * A store to a local variable takes it as well, since the object then outlives the
 * expression. A pop drops the object without taking it.</p>
 */
final class Uses extends SourceInterpreter {

    private final Map<AbstractInsnNode, Set<Map.Entry<AbstractInsnNode, Integer>>> all;

    Uses() {
        this(new HashMap<>(0));
    }

    private Uses(final Map<AbstractInsnNode, Set<Map.Entry<AbstractInsnNode, Integer>>> all) {
        super(Opcodes.ASM9);
        this.all = all;
    }

    @Override
    public SourceValue copyOperation(final AbstractInsnNode insn, final SourceValue value) {
        final SourceValue copy;
        if (insn.getOpcode() >= Opcodes.DUP && insn.getOpcode() <= Opcodes.SWAP) {
            copy = value;
        } else {
            if (insn.getOpcode() >= Opcodes.ISTORE && insn.getOpcode() <= Opcodes.ASTORE) {
                this.take(insn, 0, value);
            }
            copy = super.copyOperation(insn, value);
        }
        return copy;
    }

    @Override
    public SourceValue unaryOperation(final AbstractInsnNode insn, final SourceValue value) {
        this.take(insn, 0, value);
        return super.unaryOperation(insn, value);
    }

    @Override
    public SourceValue binaryOperation(
        final AbstractInsnNode insn,
        final SourceValue first,
        final SourceValue second
    ) {
        this.take(insn, 0, first);
        this.take(insn, 1, second);
        return super.binaryOperation(insn, first, second);
    }

    @Override
    public SourceValue ternaryOperation(
        final AbstractInsnNode insn,
        final SourceValue first,
        final SourceValue second,
        final SourceValue third
    ) {
        this.take(insn, 0, first);
        this.take(insn, 1, second);
        this.take(insn, 2, third);
        return super.ternaryOperation(insn, first, second, third);
    }

    @Override
    public SourceValue naryOperation(final AbstractInsnNode insn, final List<? extends SourceValue> values) {
        for (int idx = 0; idx < values.size(); ++idx) {
            this.take(insn, idx, values.get(idx));
        }
        return super.naryOperation(insn, values);
    }

    @Override
    public void returnOperation(
        final AbstractInsnNode insn,
        final SourceValue value,
        final SourceValue expected
    ) {
        this.take(insn, 0, value);
        super.returnOperation(insn, value, expected);
    }

    Disposal disposal(final TypeInsnNode site, final Lineage lineage, final Escapes escapes) {
        final Set<Map.Entry<AbstractInsnNode, Integer>> taken = this.all.getOrDefault(site, Collections.emptySet());
        final MethodInsnNode[] inits = taken.stream()
            .filter(use -> use.getValue() == 0 && use.getKey().getOpcode() == Opcodes.INVOKESPECIAL)
            .map(Map.Entry::getKey)
            .map(MethodInsnNode.class::cast)
            .filter(insn -> "<init>".equals(insn.name))
            .toArray(MethodInsnNode[]::new);
        final MethodInsnNode[] calls = taken.stream()
            .filter(use -> use.getValue() == 0)
            .map(Map.Entry::getKey)
            .filter(
                insn -> insn.getOpcode() == Opcodes.INVOKEVIRTUAL || insn.getOpcode() == Opcodes.INVOKEINTERFACE
                    || insn.getOpcode() == Opcodes.INVOKESPECIAL && !"<init>".equals(((MethodInsnNode) insn).name)
            )
            .map(MethodInsnNode.class::cast)
            .toArray(MethodInsnNode[]::new);
        Disposal disposal = Disposal.KEPT;
        if (taken.size() == 2 && inits.length == 1 && calls.length == 1) {
            final Type result = Type.getReturnType(calls[0].desc);
            if (result.getSort() == Type.OBJECT && lineage.descends(site.desc, result.getInternalName())) {
                disposal = Disposal.CHAINED;
            } else {
                disposal = escapes.disposal(site.desc, inits[0], calls[0]);
            }
        }
        return disposal;
    }

    private void take(final AbstractInsnNode insn, final int position, final SourceValue value) {
        for (final AbstractInsnNode source : value.insns) {
            if (source.getOpcode() == Opcodes.NEW) {
                this.all.computeIfAbsent(source, key -> new HashSet<>(1))
                    .add(new AbstractMap.SimpleImmutableEntry<>(insn, position));
            }
        }
    }
}
