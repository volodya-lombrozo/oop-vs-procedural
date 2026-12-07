package agent.fixture;

import java.util.function.LongUnaryOperator;

/**
 * A program whose interface call site sees one receiver class.
 */
public final class Mono implements LongUnaryOperator {

    @Override
    public long applyAsLong(final long count) {
        final Shape shape = new Square();
        long sum = 0;
        for (long idx = 0; idx < count; ++idx) {
            sum += shape.area(idx);
        }
        return sum;
    }
}
