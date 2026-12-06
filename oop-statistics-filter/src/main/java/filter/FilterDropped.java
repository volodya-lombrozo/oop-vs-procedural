package filter;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.stream.StreamSupport;

/**
 * Command line entry that classifies the executed calls of the libraries that the study
 * leaves out, into a CSV file of the same form as the one of the analyzed libraries.
 */
public final class FilterDropped {

    public static void main(final String[] args) throws IOException {
        new Report(
            args[1],
            StreamSupport.stream(new Dropped().spliterator(), false)
                .map(framework -> framework.calls(Paths.get(args[0])))
                .toArray(StatisticsCase[]::new)
        ).make();
    }
}
