package filter.statistics;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.stream.Collectors;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/**
 * A method compiled into a class file, which YourKit names by its class, its name, and the
 * simple names of the erased types of its parameters, and whose kind its access flags tell,
 * so that the compiler, not the source code, decides what was called.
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
        return String.format(
            "%s.%s(%s)",
            this.owner.replace('/', '.'),
            this.name,
            Arrays.stream(Type.getArgumentTypes(this.descriptor))
                .map(
                    type -> {
                        final Type element;
                        final int dimensions;
                        if (type.getSort() == Type.ARRAY) {
                            element = type.getElementType();
                            dimensions = type.getDimensions();
                        } else {
                            element = type;
                            dimensions = 0;
                        }
                        return String.format(
                            "%s%s",
                            element.getClassName().substring(element.getClassName().lastIndexOf('.') + 1),
                            String.join("", Collections.nCopies(dimensions, "[]"))
                        );
                    }
                )
                .collect(Collectors.joining(", "))
        );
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
