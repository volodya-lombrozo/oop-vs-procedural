package agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Supplier;

/**
 * One call site or allocation site in the bytecode of a program, with the number of times
 * it ran and, for a site that dispatches on its receiver, the calls of each receiver class
 * that reached it, together with how many distinct receivers of that class made them.
 * Its head holds the kind of the site, the class and the method that contain it, and the
 * owner, the name, and the descriptor of the method that it calls or the class that it
 * allocates, already separated by commas.
 */
final class Site {

    private final String head;

    private final String method;

    private final LongAdder calls;

    private final ConcurrentMap<Class<?>, Receiver> receivers;

    Site(final String head, final String method) {
        this.head = head;
        this.method = method;
        this.calls = new LongAdder();
        this.receivers = new ConcurrentHashMap<>(1);
    }

    void count() {
        this.calls.increment();
    }

    void count(final Class<?> type, final int identity) {
        final Receiver receiver = this.receivers.get(type);
        if (receiver == null) {
            this.receivers.computeIfAbsent(type, key -> new Receiver()).count(identity);
        } else {
            receiver.count(identity);
        }
    }

    void reset() {
        this.calls.reset();
        this.receivers.values().forEach(Receiver::reset);
    }

    List<Supplier<String>> snapshot(final int number) {
        final List<Supplier<String>> rows = new ArrayList<>(1);
        final long plain = this.calls.sum();
        if (plain > 0) {
            rows.add(() -> String.format("%d,%s,,,,,%d", number, this.head, plain));
        }
        for (final Map.Entry<Class<?>, Receiver> entry : this.receivers.entrySet()) {
            rows.addAll(
                entry.getValue().snapshot(
                    () -> String.format(
                        "%d,%s,%s,%s",
                        number, this.head, entry.getKey().getName(),
                        new Target(entry.getKey(), this.method).name()
                    )
                )
            );
        }
        return rows;
    }
}
