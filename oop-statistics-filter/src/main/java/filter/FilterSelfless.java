package filter;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.stream.StreamSupport;

/**
 * Command line entry that labels the instance methods compiled into the JARs of every library
 * by their need for an object, reads the traced runs of every program from the directory of
 * runs, as many as the build asked for, and writes, for every library and every run, the
 * selfless methods and the calls that reached them into the selfless CSV.
 */
public final class FilterSelfless {

    public static void main(final String[] args) throws IOException {
        new Report(
            args[2],
            StreamSupport.stream(new Frameworks().spliterator(), false)
                .flatMap(framework -> framework.selfless(Paths.get(args[0]), Integer.parseInt(args[1])))
                .toArray(StatisticsCase[]::new)
        ).make();
    }
}
