package agent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The window in which the agent measures a program: it waits for the file that marks the
 * start of the window, forgets every call counted before it, waits for the file that marks
 * its end, and then writes the start, the end, and the bytes that the program allocated in
 * between into one CSV file, the counts of all sites into another, and the entries into all
 * methods into a third.
 * It freezes the counts as soon as the window ends, because the program keeps calling
 * while the agent resolves targets and formats rows.
 */
final class Watch implements Runnable {

    private final Path prefix;

    private final Sites sites;

    private final Entries entries;

    Watch(final Path prefix, final Sites sites, final Entries entries) {
        this.prefix = prefix;
        this.sites = sites;
        this.entries = entries;
    }

    @Override
    public void run() {
        final com.sun.management.ThreadMXBean threads = ManagementFactory.getPlatformMXBean(
            com.sun.management.ThreadMXBean.class
        );
        this.await("start");
        final long start = System.currentTimeMillis();
        final long before = threads.getTotalThreadAllocatedBytes();
        this.sites.reset();
        this.entries.reset();
        this.await("stop");
        final long stop = System.currentTimeMillis();
        final long after = threads.getTotalThreadAllocatedBytes();
        final Snapshot called = this.sites.snapshot();
        final Snapshot entered = this.entries.snapshot();
        final List<String> rows = new ArrayList<>(called.rows());
        rows.add(0, "site,kind,caller,method,owner,name,descriptor,receiver,target,instances,reuses,calls");
        this.write("sites.csv", rows);
        final List<String> methods = new ArrayList<>(entered.rows());
        methods.add(0, "class,method,descriptor,calls");
        this.write("methods.csv", methods);
        this.write(
            "window.csv",
            Arrays.asList("start,stop,bytes", String.format("%d,%d,%d", start, stop, after - before))
        );
    }

    private void await(final String mark) {
        final Path file = this.sibling(mark);
        try {
            while (!Files.exists(file)) {
                Thread.sleep(100L);
            }
        } catch (final InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(String.format("The agent stopped waiting for '%s'", file), ex);
        }
    }

    private void write(final String suffix, final List<String> rows) {
        final Path temp = this.sibling(String.format("%s.tmp", suffix));
        try {
            Files.write(temp, rows, StandardCharsets.UTF_8);
            Files.move(temp, this.sibling(suffix), StandardCopyOption.ATOMIC_MOVE);
        } catch (final IOException ex) {
            throw new UncheckedIOException(String.format("The agent cannot write '%s'", temp), ex);
        }
    }

    private Path sibling(final String suffix) {
        return this.prefix.resolveSibling(String.format("%s.%s", this.prefix.getFileName(), suffix));
    }
}
