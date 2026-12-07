package agent.fixture;

import java.util.function.LongUnaryOperator;

/**
 * A program that calls a private static method of its own in every iteration of its loop.
 */
public final class Halves implements LongUnaryOperator {

    @Override
    public long applyAsLong(final long count) {
        long sum = 0;
        for (long idx = 0; idx < count; ++idx) {
            sum += Halves.half(idx);
        }
        return sum;
    }

    private static long half(final long value) {
        return value / 2;
    }
}
