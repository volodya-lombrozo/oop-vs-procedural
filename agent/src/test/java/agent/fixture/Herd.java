package agent.fixture;

import java.util.function.LongUnaryOperator;

/**
 * A program whose virtual call site sees three receiver classes that inherit one method.
 */
public final class Herd implements LongUnaryOperator {

    @Override
    public long applyAsLong(final long count) {
        final Animal[] animals = {new Cat(), new Dog(), new Cow()};
        long sum = 0;
        for (long idx = 0; idx < count; ++idx) {
            sum += animals[(int) (idx % animals.length)].sound().length();
        }
        return sum;
    }
}
