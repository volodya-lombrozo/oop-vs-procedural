package filter.statistics;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.objectweb.asm.tree.MethodInsnNode;

/**
 * Whether the object of an allocation site, which reaches only its constructor and one call in
 * the method that allocates it, also stays inside that constructor and that call, so that it
 * really serves the call and is dropped, as the callees that both of them reach show, at any
 * depth, in the bytecode of the library, of its dependencies, and of the JDK.
 *
 * <p>The search starts at the constructor and at the method that the one call selects, and
 * goes into every callee that receives the object, as {@link Dispatch} finds it: the constructor
 * of the superclass, the private, super, and virtual methods that the object calls on itself,
 * and the methods that take it as an argument. A body that leaks the object makes the site kept.
 * A callee that returns the object leaks it too, even when its caller drops the result, which
 * leans towards fewer disposable sites. A callee that cannot be known or read, and a search that
 * meets more distinct callees than its bound, make the site unresolved, unless a leak shows up
 * first. Recursion visits every callee
 * once. The VM itself may keep an object whose class has a finalizer, which no bytecode of a
 * callee shows, so such objects are not told apart. Each body is read once for each class of object and local variable, and the verdict of
 * each start is kept, so that the sites that allocate one class share their work.</p>
 */
final class Escapes {

    private final Classpath classpath;

    private final int bound;

    private final Map<Callee, Step> steps;

    private final Map<Callee, Disposal> verdicts;

    Escapes(final Classpath classpath, final int bound) {
        this(classpath, bound, new HashMap<>(0), new HashMap<>(0));
    }

    private Escapes(
        final Classpath classpath,
        final int bound,
        final Map<Callee, Step> steps,
        final Map<Callee, Disposal> verdicts
    ) {
        this.classpath = classpath;
        this.bound = bound;
        this.steps = steps;
        this.verdicts = verdicts;
    }

    Disposal disposal(final String kind, final MethodInsnNode init, final MethodInsnNode call) {
        Disposal verdict = Disposal.DISPOSABLE;
        for (final Optional<List<Callee>> start : Arrays.asList(
            Optional.of(Collections.singletonList(new Callee(kind, init.owner, init.name + init.desc, 0))),
            new Dispatch(this.classpath, kind).callees(call, 0, false)
        )) {
            if (start.isPresent()) {
                for (final Callee callee : start.get()) {
                    verdict = this.worse(verdict, this.verdict(callee));
                }
            } else {
                verdict = this.worse(verdict, Disposal.UNRESOLVED);
            }
        }
        return verdict;
    }

    private Disposal verdict(final Callee start) {
        if (!this.verdicts.containsKey(start)) {
            this.verdicts.put(start, this.search(start));
        }
        return this.verdicts.get(start);
    }

    private Disposal search(final Callee start) {
        final Set<Callee> seen = new HashSet<>(0);
        final Deque<Callee> queue = new ArrayDeque<>(Collections.singletonList(start));
        Disposal verdict = Disposal.DISPOSABLE;
        while (!queue.isEmpty() && verdict != Disposal.KEPT) {
            final Callee callee = queue.poll();
            if (seen.add(callee)) {
                if (seen.size() > this.bound) {
                    verdict = Disposal.UNRESOLVED;
                    queue.clear();
                } else {
                    if (!this.steps.containsKey(callee)) {
                        this.steps.put(callee, callee.step(this.classpath));
                    }
                    verdict = this.worse(verdict, this.steps.get(callee).verdict());
                    queue.addAll(this.steps.get(callee).next());
                }
            }
        }
        return verdict;
    }

    private Disposal worse(final Disposal first, final Disposal second) {
        final Disposal verdict;
        if (first == Disposal.KEPT || second == Disposal.KEPT) {
            verdict = Disposal.KEPT;
        } else if (first == Disposal.UNRESOLVED || second == Disposal.UNRESOLVED) {
            verdict = Disposal.UNRESOLVED;
        } else {
            verdict = Disposal.DISPOSABLE;
        }
        return verdict;
    }
}
