package agent;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * A thread that keeps counting calls on one receiver with a few identity codes while
 * the receiver takes snapshot after snapshot, so that calls land between the reads of
 * every snapshot.
 */
final class Race implements Function<Receiver, List<String>> {

    private final int snapshots;

    private final int[] codes;

    Race(final int snapshots, final int... codes) {
        this.snapshots = snapshots;
        this.codes = codes.clone();
    }

    @Override
    public List<String> apply(final Receiver receiver) {
        final ExecutorService service = Executors.newSingleThreadExecutor();
        try {
            service.submit(
                () -> {
                    while (!Thread.currentThread().isInterrupted()) {
                        IntStream.of(this.codes).forEach(receiver::count);
                    }
                }
            );
            return IntStream.range(0, this.snapshots)
                .mapToObj(idx -> new Snapshot(receiver.snapshot(() -> "r")).rows())
                .flatMap(List::stream)
                .toList();
        } finally {
            service.shutdownNow();
            try {
                if (!service.awaitTermination(10L, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(String.format("The caller of a race of %d snapshots did not stop", this.snapshots));
                }
            } catch (final InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(String.format("The race of %d snapshots is interrupted", this.snapshots), ex);
            }
        }
    }
}
