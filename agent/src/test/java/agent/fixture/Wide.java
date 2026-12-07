package agent.fixture;

import java.util.function.LongUnaryOperator;

/**
 * A program that passes arguments of every width to a virtual method, so that a probe that
 * moves them aside must put each of them back.
 */
public final class Wide implements LongUnaryOperator {

    @Override
    public long applyAsLong(final long count) {
        final StringBuilder text = new StringBuilder(0);
        long sum = 0;
        for (long idx = 0; idx < count; ++idx) {
            sum += this.mix(idx, idx * 0.5, (int) idx % 7, text.append('x'), idx % 2 == 0);
        }
        return sum;
    }

    private long mix(final long first, final double second, final int third, final CharSequence fourth, final boolean fifth) {
        return first * 3 + (long) (second * 5) + third * 7L + fourth.length() * 11L + (fifth ? 13 : 17);
    }
}
