package agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * One call site or allocation site in the bytecode of a program, with the number of times
 * it ran and, for a site that dispatches on its receiver, the number of times each receiver
 * class reached it.
 * Its head holds the kind of the site, the class and the method that contain it, and the
 * owner, the name, and the descriptor of the method that it calls or the class that it
 * allocates, already separated by commas.
 */
final class Site {

    private final String head;

    private final String method;

    private final LongAdder calls;

    private final ConcurrentMap<Class<?>, LongAdder> receivers;

    Site(final String head, final String method) {
        this.head = head;
        this.method = method;
        this.calls = new LongAdder();
        this.receivers = new ConcurrentHashMap<>(1);
    }

    void count() {
        this.calls.increment();
    }

    void count(final Class<?> receiver) {
        final LongAdder adder = this.receivers.get(receiver);
        if (adder == null) {
            this.receivers.computeIfAbsent(receiver, key -> new LongAdder()).increment();
        } else {
            adder.increment();
        }
    }

    void reset() {
        this.calls.reset();
        this.receivers.values().forEach(LongAdder::reset);
    }

    List<String> rows(final int number) {
        final List<String> rows = new ArrayList<>(1);
        final long plain = this.calls.sum();
        if (plain > 0) {
            rows.add(String.format("%d,%s,,,%d", number, this.head, plain));
        }
        for (final Map.Entry<Class<?>, LongAdder> entry : this.receivers.entrySet()) {
            final long sum = entry.getValue().sum();
            if (sum > 0) {
                rows.add(
                    String.format(
                        "%d,%s,%s,%s,%d",
                        number, this.head, entry.getKey().getName(),
                        new Target(entry.getKey(), this.method).name(), sum
                    )
                );
            }
        }
        return rows;
    }
}
