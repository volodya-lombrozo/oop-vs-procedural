package filter.statistics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The callees that one call may reach when it takes the object of a known class, as its
 * receiver or as one of its arguments, or nothing when they cannot be known.
 *
 * <p>A static call, a constructor, and an invokespecial of a private or a super method reach
 * the method that their owner names, looked up as the JVM resolves it, and so does a virtual
 * or interface call of a private method, which a nestmate makes since Java 11. Any other virtual
 * or interface call whose receiver is the object dispatches by the class of the object, which the
 * allocation fixed, so the callee is the method that the JVM selects from that class up its superclasses,
 * and then among the default methods of its superinterfaces, at any depth. A package-private
 * method that a class of another package redeclares does not override it, so when the nearest
 * method is package-private, every method further up, and every default method, counts too.
 * A call that passes the object as an argument to another receiver reaches a method of a class
 * that nothing here knows, unless the class of the receiver is final or the method is private
 * or final, so its callees cannot be known. The concatenation of strings calls toString on the
 * object. A class that the classpath misses leaves the callees unknown.</p>
 */
final class Dispatch {

    private final Classpath classpath;

    private final String kind;

    Dispatch(final Classpath classpath, final String kind) {
        this.classpath = classpath;
        this.kind = kind;
    }

    Optional<List<Callee>> callees(final AbstractInsnNode insn, final int position, final boolean doubtful) {
        final Optional<List<Callee>> found;
        if (insn.getOpcode() == Opcodes.INVOKEDYNAMIC) {
            found = this.selected(this.kind, "java/lang/Object", "toString", "()Ljava/lang/String;", 0);
        } else {
            final MethodInsnNode call = (MethodInsnNode) insn;
            final boolean statical = call.getOpcode() == Opcodes.INVOKESTATIC;
            final int slot = this.slot(call.desc, statical, position);
            if (statical) {
                found = this.resolved(call.owner, call.name, call.desc, slot, true);
            } else if (call.getOpcode() == Opcodes.INVOKESPECIAL && "<init>".equals(call.name)) {
                found = this.declared(call.owner, call.name, call.desc, slot);
            } else if (call.getOpcode() == Opcodes.INVOKESPECIAL) {
                found = this.special(call.owner, call.name, call.desc, slot);
            } else if (this.secret(call.owner, call.name, call.desc)) {
                found = this.declared(call.owner, call.name, call.desc, slot);
            } else if (position == 0 || !doubtful) {
                found = this.selected(this.kind, call.owner, call.name, call.desc, slot);
            } else if (call.getOpcode() == Opcodes.INVOKEVIRTUAL) {
                found = this.fixed(call.owner, call.name, call.desc, slot);
            } else {
                found = Optional.empty();
            }
        }
        return found;
    }

    private boolean secret(final String owner, final String name, final String desc) {
        return this.classpath.node(owner).map(
            node -> node.methods.stream().anyMatch(
                method -> method.name.equals(name) && method.desc.equals(desc)
                    && (method.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)) == Opcodes.ACC_PRIVATE
            )
        ).orElse(false);
    }

    private Optional<List<Callee>> selected(
        final String start,
        final String owner,
        final String name,
        final String desc,
        final int slot
    ) {
        final List<Callee> found = new ArrayList<>(0);
        final List<ClassNode> chain = new ArrayList<>(0);
        boolean missing = false;
        boolean done = false;
        Optional<String> current = Optional.of(start);
        while (current.isPresent() && !done && !missing) {
            final Optional<ClassNode> node = this.classpath.node(current.get());
            if (node.isPresent()) {
                chain.add(node.get());
                for (final MethodNode method : node.get().methods) {
                    if (method.name.equals(name) && method.desc.equals(desc)
                        && (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) == 0
                        && ((method.access & Opcodes.ACC_PRIVATE) == 0 || node.get().name.equals(owner))) {
                        found.add(new Callee(this.kind, node.get().name, name + desc, slot));
                        done = (method.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED | Opcodes.ACC_PRIVATE)) != 0;
                    }
                }
                current = Optional.ofNullable(node.get().superName);
            } else {
                missing = true;
            }
        }
        Optional<List<Callee>> result = Optional.empty();
        if (!missing && !done) {
            result = this.defaults(chain, name, desc, slot).map(
                defaults -> {
                    found.addAll(defaults);
                    return found;
                }
            );
        } else if (!missing) {
            result = Optional.of(found);
        }
        return result.filter(list -> !list.isEmpty());
    }

    private Optional<List<Callee>> defaults(
        final List<ClassNode> chain,
        final String name,
        final String desc,
        final int slot
    ) {
        final Deque<String> queue = chain.stream()
            .flatMap(node -> node.interfaces.stream())
            .collect(Collectors.toCollection(ArrayDeque::new));
        final Set<String> seen = new HashSet<>(0);
        final List<Callee> found = new ArrayList<>(0);
        boolean missing = false;
        while (!queue.isEmpty() && !missing) {
            final String face = queue.poll();
            if (seen.add(face)) {
                final Optional<ClassNode> node = this.classpath.node(face);
                if (node.isPresent()) {
                    node.get().methods.stream()
                        .filter(method -> method.name.equals(name) && method.desc.equals(desc))
                        .filter(method -> (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_PRIVATE)) == 0)
                        .forEach(method -> found.add(new Callee(this.kind, face, name + desc, slot)));
                    queue.addAll(node.get().interfaces);
                } else {
                    missing = true;
                }
            }
        }
        Optional<List<Callee>> result = Optional.of(found);
        if (missing) {
            result = Optional.empty();
        }
        return result;
    }

    private Optional<List<Callee>> resolved(
        final String owner,
        final String name,
        final String desc,
        final int slot,
        final boolean statical
    ) {
        return this.declaration(owner, name, desc, statical)
            .map(node -> Collections.singletonList(new Callee(this.kind, node.name, name + desc, slot)));
    }

    private Optional<ClassNode> declaration(
        final String owner,
        final String name,
        final String desc,
        final boolean statical
    ) {
        Optional<ClassNode> found = Optional.empty();
        boolean over = false;
        Optional<String> current = Optional.of(owner);
        while (current.isPresent() && !over) {
            final Optional<ClassNode> node = this.classpath.node(current.get());
            over = !node.isPresent();
            if (node.isPresent()) {
                if (node.get().methods.stream().anyMatch(
                    method -> method.name.equals(name) && method.desc.equals(desc)
                        && ((method.access & Opcodes.ACC_STATIC) != 0) == statical
                )) {
                    found = node;
                    over = true;
                }
                current = Optional.ofNullable(node.get().superName);
            }
        }
        return found;
    }

    private Optional<List<Callee>> declared(final String owner, final String name, final String desc, final int slot) {
        return this.classpath.node(owner)
            .filter(node -> node.methods.stream().anyMatch(method -> method.name.equals(name) && method.desc.equals(desc)))
            .map(node -> Collections.singletonList(new Callee(this.kind, owner, name + desc, slot)));
    }

    private Optional<List<Callee>> special(final String owner, final String name, final String desc, final int slot) {
        return this.classpath.node(owner).flatMap(
            node -> {
                final Optional<List<Callee>> found;
                if ((node.access & Opcodes.ACC_INTERFACE) != 0) {
                    found = this.declared(owner, name, desc, slot);
                } else {
                    found = this.selected(owner, owner, name, desc, slot);
                }
                return found;
            }
        );
    }

    private Optional<List<Callee>> fixed(final String owner, final String name, final String desc, final int slot) {
        return this.classpath.node(owner).flatMap(
            node -> {
                final Optional<List<Callee>> found;
                if ((node.access & Opcodes.ACC_FINAL) != 0) {
                    found = this.selected(owner, owner, name, desc, slot);
                } else {
                    found = this.declaration(owner, name, desc, false)
                        .filter(
                            declarer -> declarer.methods.stream()
                                .filter(method -> method.name.equals(name) && method.desc.equals(desc))
                                .anyMatch(
                                    method -> (method.access & (Opcodes.ACC_FINAL | Opcodes.ACC_PRIVATE)) != 0
                                        && (method.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0
                                )
                        )
                        .map(declarer -> Collections.singletonList(new Callee(this.kind, declarer.name, name + desc, slot)));
                }
                return found;
            }
        );
    }

    private int slot(final String desc, final boolean statical, final int position) {
        int slot = 0;
        if (statical || position > 0) {
            final Type[] args = Type.getArgumentTypes(desc);
            int first = 0;
            if (!statical) {
                slot = 1;
                first = 1;
            }
            for (int idx = first; idx < position; ++idx) {
                slot += args[idx - first].getSize();
            }
        }
        return slot;
    }
}
