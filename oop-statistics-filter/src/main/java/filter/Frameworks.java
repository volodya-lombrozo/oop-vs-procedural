package filter;

import java.util.Iterator;
import java.util.stream.StreamSupport;

/**
 * All libraries analyzed in the profiles, one per repository at the newest version that
 * a profile used, each with its profile, its sources, and its packages, taken from the
 * programs in the order in which the CSV files and the paper list them.
 */
final class Frameworks implements Iterable<Framework> {

    @Override
    public Iterator<Framework> iterator() {
        return StreamSupport.stream(new Programs().spliterator(), false)
            .flatMap(ProfiledProgram::frameworks)
            .iterator();
    }
}
