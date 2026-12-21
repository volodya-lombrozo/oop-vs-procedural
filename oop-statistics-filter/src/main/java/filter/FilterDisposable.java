package filter;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.stream.StreamSupport;

/**
 * Command line entry that labels the allocation sites compiled into the JARs of every library
 * by what happens to the object that each of them creates, reads the probed runs of every
 * program from the directory of runs, as many as the build asked for, and writes, for every
 * library and every run, the allocations of its disposable sites into the disposable CSV.
 */
public final class FilterDisposable {

    public static void main(final String[] args) throws IOException {
        new Report(
            args[2],
            StreamSupport.stream(new Frameworks().spliterator(), false)
                .flatMap(framework -> framework.disposable(Paths.get(args[0]), Integer.parseInt(args[1])))
                .toArray(StatisticsCase[]::new)
        ).make();
    }
}
