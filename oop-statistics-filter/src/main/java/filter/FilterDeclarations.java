package filter;

import java.io.IOException;
import java.util.stream.StreamSupport;

/**
 * Command line entry that counts the methods and constructors declared in the production
 * sources of every framework and writes the counts into the declarations CSV.
 */
public final class FilterDeclarations {

    public static void main(final String[] args) throws IOException {
        new Report(
            args[0],
            StreamSupport.stream(new Frameworks().spliterator(), false)
                .map(Framework::declarations)
                .toArray(StatisticsCase[]::new)
        ).make();
    }
}
