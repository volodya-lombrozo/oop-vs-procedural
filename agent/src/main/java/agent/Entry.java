package agent;

import java.util.List;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Supplier;

/**
 * One method in the bytecode of a program, with the number of times the program entered it.
 * Its head holds the class that declares the method, its name, and its descriptor,
 * already separated by commas.
 */
final class Entry {

    private final String head;

    private final LongAdder calls;

    Entry(final String head) {
        this.head = head;
        this.calls = new LongAdder();
    }

    void count() {
        this.calls.increment();
    }

    void reset() {
        this.calls.reset();
    }

    List<Supplier<String>> snapshot() {
        final long sum = this.calls.sum();
        return sum > 0
            ? List.of(() -> String.format("%s,%d", this.head, sum))
            : List.of();
    }
}
