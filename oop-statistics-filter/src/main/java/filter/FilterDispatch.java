package filter;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.stream.StreamSupport;

/**
 * Command line entry that reads the probed runs of every program from the directory of runs,
 * as many as the build asked for, and writes, for every library and every run, how the calls
 * of its classes were bound and dispatched into the dispatch CSV.
 */
public final class FilterDispatch {

    public static void main(final String[] args) throws IOException {
        new Report(
            args[2],
            StreamSupport.stream(new Frameworks().spliterator(), false)
                .flatMap(framework -> framework.dispatch(Paths.get(args[0]), Integer.parseInt(args[1])))
                .toArray(StatisticsCase[]::new)
        ).make();
    }
}
