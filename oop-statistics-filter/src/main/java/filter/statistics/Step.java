package filter.statistics;

import java.util.List;

/**
 * What the body of one callee alone tells about the object that it receives: that the body
 * leaks it, that the body cannot be read or passes it to a call whose callee cannot be known,
 * or neither, next to the callees that the body passes it to, which decide the rest.
 */
final class Step {

    private final Disposal verdict;

    private final List<Callee> next;

    Step(final Disposal verdict, final List<Callee> next) {
        this.verdict = verdict;
        this.next = next;
    }

    Disposal verdict() {
        return this.verdict;
    }

    List<Callee> next() {
        return this.next;
    }
}
