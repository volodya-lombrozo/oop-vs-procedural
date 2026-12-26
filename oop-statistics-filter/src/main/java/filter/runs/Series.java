package filter.runs;

import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * The runs of one program in one mode, numbered from one up to the number of runs that the
 * build asked for, so that a run left over from an earlier build with more runs never counts.
 */
public final class Series implements Iterable<Run> {

    private final Path dir;

    private final String mode;

    private final int count;

    public Series(final Path dir, final String mode, final int count) {
        this.dir = dir;
        this.mode = mode;
        this.count = count;
    }

    @Override
    public Iterator<Run> iterator() {
        return IntStream.rangeClosed(1, this.count)
            .mapToObj(turn -> new Run(this.dir, String.format(Locale.ROOT, "%s-%d", this.mode, turn)))
            .collect(Collectors.toList())
            .iterator();
    }
}
