package filter;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.stream.StreamSupport;

/**
 * Command line entry that reads the three runs of every program from the directory of runs
 * and writes, for every program, the bytes that it allocated per request with and without
 * escape analysis into the allocations CSV.
 */
public final class FilterAllocations {

    public static void main(final String[] args) throws IOException {
        new Report(
            args[1],
            StreamSupport.stream(new Programs().spliterator(), false)
                .map(program -> program.allocation(Paths.get(args[0])))
                .toArray(StatisticsCase[]::new)
        ).make();
    }
}
