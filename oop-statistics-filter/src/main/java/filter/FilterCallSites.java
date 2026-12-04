package filter;

import java.io.IOException;
import java.util.stream.StreamSupport;

/**
 * Command line entry that counts the call sites in the production sources of every
 * framework, by the kind of method or constructor they reach, and writes the counts into
 * the call sites CSV.
 */
public final class FilterCallSites {

    public static void main(final String[] args) throws IOException {
        new Report(
            args[0],
            StreamSupport.stream(new Frameworks().spliterator(), false)
                .map(Framework::sites)
                .toArray(StatisticsCase[]::new)
        ).make();
    }
}
