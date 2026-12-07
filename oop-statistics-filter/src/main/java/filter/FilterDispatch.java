package filter;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.stream.StreamSupport;

/**
 * Command line entry that reads the probed run of every program from the directory of runs
 * and writes, for every library, how the calls of its classes were bound and dispatched into
 * the dispatch CSV.
 */
public final class FilterDispatch {

    public static void main(final String[] args) throws IOException {
        new Report(
            args[1],
            StreamSupport.stream(new Frameworks().spliterator(), false)
                .map(framework -> framework.dispatch(Paths.get(args[0])))
                .toArray(StatisticsCase[]::new)
        ).make();
    }
}
