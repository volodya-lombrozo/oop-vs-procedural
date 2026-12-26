package filter.runs;

import filter.CSV;
import filter.csv.CSVLocal;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * The methods that the agent counted in the traced runs of one program, one CSV file for each
 * run, numbered from one up to the number of runs that the build asked for, so that a file
 * left over from an earlier build with more runs never counts.
 */
public final class Traces implements Iterable<CSV> {

    private final Path dir;

    private final int count;

    public Traces(final Path dir, final int count) {
        this.dir = dir;
        this.count = count;
    }

    @Override
    public Iterator<CSV> iterator() {
        return IntStream.rangeClosed(1, this.count)
            .mapToObj(run -> (CSV) new CSVLocal(this.dir, String.format(Locale.ROOT, "traced-%d.methods.csv", run)))
            .collect(Collectors.toList())
            .iterator();
    }
}
