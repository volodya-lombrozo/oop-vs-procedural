package filter.selection;

import java.time.Duration;

/**
 * Text of an origin that may fail for a moment, such as a web server that answers 503, read
 * again after a pause until it succeeds or a bounded number of attempts runs out, when the
 * last failure goes on to the caller.
 */
public final class Retried implements Text {

    private final Text origin;

    private final int attempts;

    private final Duration pause;

    public Retried(final Text origin, final int attempts, final Duration pause) {
        this.origin = origin;
        this.attempts = attempts;
        this.pause = pause;
    }

    @Override
    public String text() {
        for (int attempt = 1; attempt < this.attempts; ++attempt) {
            try {
                return this.origin.text();
            } catch (final IllegalStateException ex) {
                try {
                    Thread.sleep(this.pause.toMillis());
                } catch (final InterruptedException interrupt) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("The pause between attempts to read the text was interrupted", interrupt);
                }
            }
        }
        return this.origin.text();
    }
}
