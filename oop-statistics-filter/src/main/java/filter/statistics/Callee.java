package filter.statistics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;

/**
 * One method, named by the class that declares it and by its name with its descriptor, that receives
 * an object of a known class in one of its local variables, the receiver or a parameter, so that
 * its body can tell whether the object goes beyond it.
 *
 * <p>The class of the object is part of the callee, since a call that the body makes on the
 * object dispatches by that class. A method that no class of the classpath declares, and an
 * abstract or a native method, which has no body to read, give an unresolved step, and so does a
 * body whose data flow ASM cannot follow, which a warning names.</p>
 */
final class Callee {

    private final String kind;

    private final String owner;

    private final String method;

    private final int slot;

    Callee(final String kind, final String owner, final String method, final int slot) {
        this.kind = kind;
        this.owner = owner;
        this.method = method;
        this.slot = slot;
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof Callee && this.key().equals(((Callee) other).key());
    }

    @Override
    public int hashCode() {
        return this.key().hashCode();
    }

    @Override
    public String toString() {
        return this.key();
    }

    Step step(final Classpath classpath) {
        final Optional<MethodNode> method = classpath.node(this.owner).flatMap(
            node -> node.methods.stream()
                .filter(candidate -> this.method.equals(candidate.name + candidate.desc))
                .findFirst()
        );
        Step step = new Step(Disposal.UNRESOLVED, Collections.emptyList());
        if (method.isPresent() && (method.get().access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0) {
            final Flow flow = new Flow(this.slot);
            try {
                new Analyzer<>(flow).analyze(this.owner, method.get());
                step = this.after(flow, new Dispatch(classpath, this.kind));
            } catch (final AnalyzerException ex) {
                Logger.getLogger(Callee.class.getName()).warning(
                    String.format(
                        "Cannot follow the data flow of %s.%s, so the sites whose object reaches it stay unresolved: %s",
                        this.owner, this.method, ex.getMessage()
                    )
                );
            }
        }
        return step;
    }

    private Step after(final Flow flow, final Dispatch dispatch) {
        Disposal verdict = Disposal.DISPOSABLE;
        final List<Callee> next = new ArrayList<>(0);
        if (flow.leaky()) {
            verdict = Disposal.KEPT;
        } else {
            for (final Map.Entry<AbstractInsnNode, Set<Integer>> call : flow.calls().entrySet()) {
                for (final int position : call.getValue()) {
                    final Optional<List<Callee>> found = dispatch.callees(call.getKey(), position, flow.doubtful(call.getKey()));
                    if (found.isPresent()) {
                        next.addAll(found.get());
                    } else {
                        verdict = Disposal.UNRESOLVED;
                    }
                }
            }
        }
        return new Step(verdict, next);
    }

    private String key() {
        return String.format("%s|%s.%s|%d", this.kind, this.owner, this.method, this.slot);
    }
}
