package agent;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.LongAdder;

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

    List<String> rows() {
        final long sum = this.calls.sum();
        List<String> rows = Collections.emptyList();
        if (sum > 0) {
            rows = Collections.singletonList(String.format("%s,%d", this.head, sum));
        }
        return rows;
    }
}
