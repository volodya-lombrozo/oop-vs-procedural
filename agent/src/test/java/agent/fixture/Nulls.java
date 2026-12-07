package agent.fixture;

import java.util.function.LongUnaryOperator;

/**
 * A program that calls a method on a missing receiver and counts the failures that follow.
 */
public final class Nulls implements LongUnaryOperator {

    @Override
    public long applyAsLong(final long count) {
        final Shape[] shapes = new Shape[1];
        long failures = 0;
        for (long idx = 0; idx < count; ++idx) {
            try {
                shapes[0].area(idx);
            } catch (final NullPointerException ex) {
                ++failures;
            }
        }
        return failures;
    }
}
