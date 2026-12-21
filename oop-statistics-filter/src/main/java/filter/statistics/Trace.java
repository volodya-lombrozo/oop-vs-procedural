package filter.statistics;

import java.util.Objects;
import org.objectweb.asm.tree.analysis.Value;

/**
 * A value on the operand stack or in a local variable of a method body, with its size in
 * slots, that may be the object which the analysis follows, may be another value, or may be
 * either of them where two paths through the body meet.
 */
final class Trace implements Value {

    private final int size;

    private final boolean mine;

    private final boolean alien;

    Trace(final int size, final boolean mine, final boolean alien) {
        this.size = size;
        this.mine = mine;
        this.alien = alien;
    }

    @Override
    public int getSize() {
        return this.size;
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof Trace && ((Trace) other).size == this.size
            && ((Trace) other).mine == this.mine && ((Trace) other).alien == this.alien;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.size, this.mine, this.alien);
    }

    boolean maybe() {
        return this.mine;
    }

    boolean surely() {
        return this.mine && !this.alien;
    }

    Trace merge(final Trace other) {
        final Trace merged;
        if (other.size != this.size) {
            merged = new Trace(1, this.mine || other.mine, true);
        } else {
            merged = new Trace(this.size, this.mine || other.mine, this.alien || other.alien);
        }
        return merged;
    }
}
