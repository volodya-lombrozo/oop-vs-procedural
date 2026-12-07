package agent.fixture;

import java.util.function.LongUnaryOperator;

/**
 * A program that allocates one object in every iteration of its loop.
 */
public final class Litter implements LongUnaryOperator {

    @Override
    public long applyAsLong(final long count) {
        long sum = 0;
        for (long idx = 0; idx < count; ++idx) {
            sum += new Square().area(idx);
        }
        return sum;
    }
}
