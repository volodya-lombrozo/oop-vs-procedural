package filter.statistics;

/**
 * What the bytecode of a method tells about the object that one allocation site creates:
 * the object is the receiver of one call and nothing else, so that it serves that call and
 * is dropped; it is the receiver of one call that returns a class it belongs to, so that the
 * call may return the object itself and pass it on to further calls, as a fluent builder and
 * the string builder of a concatenation do; or it lives longer than one call.
 */
public enum Disposal {
    DISPOSABLE,
    CHAINED,
    KEPT
}
