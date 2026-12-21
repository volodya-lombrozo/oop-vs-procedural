package agent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * A few threads that a barrier releases together, each counting the same identity codes
 * in the same order a number of times on one receiver, while the receiver takes snapshot
 * after snapshot until they finish, so that calls land between the reads of a snapshot.
 */
final class Race implements Function<Receiver, List<String>> {

    private final int threads;

    private final int laps;

    private final int[] codes;

    Race(final int threads, final int laps, final int... codes) {
        this.threads = threads;
        this.laps = laps;
        this.codes = codes.clone();
    }

    @Override
    public List<String> apply(final Receiver receiver) {
        final CyclicBarrier barrier = new CyclicBarrier(this.threads + 1);
        final ExecutorService service = Executors.newFixedThreadPool(this.threads);
        try {
            final List<Future<Integer>> futures = IntStream.range(0, this.threads)
                .mapToObj(
                    thread -> service.submit(
                        () -> {
                            barrier.await(10L, TimeUnit.SECONDS);
                            for (int lap = 0; lap < this.laps; ++lap) {
                                IntStream.of(this.codes).forEach(receiver::count);
                            }
                            return this.laps;
                        }
                    )
                )
                .toList();
            barrier.await(10L, TimeUnit.SECONDS);
            final List<String> rows = new ArrayList<>(0);
            while (!futures.stream().allMatch(Future::isDone)) {
                rows.addAll(new Snapshot(receiver.snapshot(() -> "r")).rows());
            }
            for (final Future<Integer> future : futures) {
                future.get(10L, TimeUnit.SECONDS);
            }
            return List.copyOf(rows);
        } catch (final InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(String.format("The race of %d threads is interrupted", this.threads), ex);
        } catch (final BrokenBarrierException | ExecutionException | TimeoutException ex) {
            throw new IllegalStateException(String.format("The race of %d threads did not finish counting", this.threads), ex);
        } finally {
            service.shutdownNow();
        }
    }
}
