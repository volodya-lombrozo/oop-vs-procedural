package agent.fixture;

import java.util.function.LongUnaryOperator;

/**
 * A program whose interface call site sees three receiver classes in turn.
 */
public final class Mega implements LongUnaryOperator {

    @Override
    public long applyAsLong(final long count) {
        final Shape[] shapes = {new Square(), new Circle(), new Triangle()};
        long sum = 0;
        for (long idx = 0; idx < count; ++idx) {
            sum += shapes[(int) (idx % shapes.length)].area(idx);
        }
        return sum;
    }
}
