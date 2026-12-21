package agent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * A crowd of threads that a barrier releases together, each counting every identity
 * code once on one receiver in an order of its own, so that their probes contend for
 * the same slots of its table.
 */
final class Crowd implements Consumer<Receiver> {

    private final int threads;

    private final int[] codes;

    Crowd(final int threads, final int... codes) {
        this.threads = threads;
        this.codes = codes.clone();
    }

    @Override
    public void accept(final Receiver receiver) {
        final CyclicBarrier barrier = new CyclicBarrier(this.threads);
        final ExecutorService service = Executors.newFixedThreadPool(this.threads);
        try {
            final List<Future<Integer>> futures = IntStream.range(0, this.threads)
                .mapToObj(
                    thread -> service.submit(
                        () -> {
                            final List<Integer> order = new ArrayList<>(IntStream.of(this.codes).boxed().toList());
                            Collections.shuffle(order);
                            barrier.await(10L, TimeUnit.SECONDS);
                            order.forEach(receiver::count);
                            return order.size();
                        }
                    )
                )
                .toList();
            for (final Future<Integer> future : futures) {
                future.get(10L, TimeUnit.SECONDS);
            }
        } catch (final InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(String.format("The crowd of %d threads is interrupted", this.threads), ex);
        } catch (final ExecutionException | TimeoutException ex) {
            throw new IllegalStateException(String.format("The crowd of %d threads did not finish counting", this.threads), ex);
        } finally {
            service.shutdownNow();
        }
    }
}
