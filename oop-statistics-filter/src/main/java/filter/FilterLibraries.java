package filter;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.stream.StreamSupport;

/**
 * Filter libraries and classify them by modifiers.
 * The new approach comparing with {@link filter.FilterLibraries}.
 */
public class FilterLibraries {

    public static void main(final String[] args) throws IOException {
        new Report(
            args[1],
            StreamSupport.stream(new Frameworks().spliterator(), false)
                .map(framework -> framework.calls(Paths.get(args[0])))
                .toArray(StatisticsCase[]::new)
        ).make();
    }

}
