package filter.statistics;

import java.util.EnumSet;
import org.objectweb.asm.Opcodes;

/**
 * A method compiled into a class file, which the agent names by its class, its name, and its
 * descriptor, and whose kind its access flags tell, so that the compiler, not the source code,
 * decides what was called.
 */
final class CompiledMethod {

    private final String owner;

    private final int access;

    private final String name;

    private final String descriptor;

    CompiledMethod(final String owner, final int access, final String name, final String descriptor) {
        this.owner = owner;
        this.access = access;
        this.name = name;
        this.descriptor = descriptor;
    }

    String signature() {
        return String.format("%s.%s%s", this.owner.replace('/', '.'), this.name, this.descriptor);
    }

    Modifiers modifiers() {
        final Modifiers modifiers;
        if ((this.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) {
            modifiers = new Modifiers(Modifier.SYNTHETIC);
        } else if ("<init>".equals(this.name)) {
            modifiers = new Modifiers(Modifier.CONSTRUCTOR);
        } else {
            final EnumSet<Modifier> all = EnumSet.noneOf(Modifier.class);
            if ((this.access & Opcodes.ACC_STATIC) == 0) {
                all.add(Modifier.INSTANCE);
            } else {
                all.add(Modifier.STATIC);
            }
            if ((this.access & Opcodes.ACC_PUBLIC) != 0) {
                all.add(Modifier.PUBLIC);
            } else if ((this.access & Opcodes.ACC_PRIVATE) != 0) {
                all.add(Modifier.PRIVATE);
            } else if ((this.access & Opcodes.ACC_PROTECTED) != 0) {
                all.add(Modifier.PROTECTED);
            } else {
                all.add(Modifier.PACKAGE_PRIVATE);
            }
            modifiers = new Modifiers(all);
        }
        return modifiers;
    }
}
