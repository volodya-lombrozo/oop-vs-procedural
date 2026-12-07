package filter;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.stream.StreamSupport;

/**
 * Command line entry that reads the traced runs of every program from the directory of runs,
 * as many as the build asked for, and writes, for every library and every run, the calls of
 * its methods by their kinds into the libraries CSV.
 */
public class FilterLibraries {

    public static void main(final String[] args) throws IOException {
        new Report(
            args[2],
            StreamSupport.stream(new Frameworks().spliterator(), false)
                .flatMap(framework -> framework.calls(Paths.get(args[0]), Integer.parseInt(args[1])))
                .toArray(StatisticsCase[]::new)
        ).make();
    }

}
