package agent.fixture;

import java.util.function.LongUnaryOperator;

/**
 * A program that calls one static method in a loop.
 */
public final class Statics implements LongUnaryOperator {

    @Override
    public long applyAsLong(final long count) {
        long sum = 0;
        for (long idx = 0; idx < count; ++idx) {
            sum = Long.sum(sum, idx);
        }
        return sum;
    }
}
