package filter.statistics;

/**
 * What the bytecode of a method tells about the object that one allocation site creates:
 * the object is the receiver of one call and nothing else, so that it serves that call and
 * is dropped; it is the receiver of one call that returns a class it belongs to, so that the
 * call may return the object itself and pass it on to further calls, as a fluent builder and
 * the string builder of a concatenation do; it lives longer than one call, in the method that
 * allocates it or inside its constructor or its call; or its constructor or its call reach a
 * callee that the analysis cannot follow, so that nobody can tell whether it is dropped.
 */
public enum Disposal {
    DISPOSABLE,
    CHAINED,
    KEPT,
    UNRESOLVED;

    Disposal worse(final Disposal other) {
        final Disposal verdict;
        if (this == Disposal.KEPT || other == Disposal.KEPT) {
            verdict = Disposal.KEPT;
        } else if (this == Disposal.UNRESOLVED || other == Disposal.UNRESOLVED) {
            verdict = Disposal.UNRESOLVED;
        } else {
            verdict = Disposal.DISPOSABLE;
        }
        return verdict;
    }
}
