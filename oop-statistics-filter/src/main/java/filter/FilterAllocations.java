package filter;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.stream.StreamSupport;

/**
 * Command line entry that reads the runs of every program with escape analysis and without it,
 * under C2 and under Graal, and with probes from the directory of runs, as many of each as the
 * build asked for, and writes, for every program, the bytes that it allocated per request with
 * and without the escape analysis of each compiler into the allocations CSV.
 */
public final class FilterAllocations {

    public static void main(final String[] args) throws IOException {
        new Report(
            args[2],
            StreamSupport.stream(new Programs().spliterator(), false)
                .map(program -> program.allocation(Paths.get(args[0]), Integer.parseInt(args[1])))
                .toArray(StatisticsCase[]::new)
        ).make();
    }
}
