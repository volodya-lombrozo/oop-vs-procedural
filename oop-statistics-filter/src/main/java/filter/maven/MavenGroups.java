package filter.maven;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Iterator;
import java.util.stream.StreamSupport;

/**
 * The JARs of a library whose modules several Maven groups release, such as the core
 * and the containers of Jersey, taken group by group, with the JARs that the modules of
 * all the groups depend on.
 */
public final class MavenGroups implements Modules {

    private final Modules[] groups;

    public MavenGroups(final Modules... groups) {
        this.groups = groups.clone();
    }

    @Override
    public Iterator<Path> iterator() {
        return Arrays.stream(this.groups)
            .flatMap(group -> StreamSupport.stream(group.spliterator(), false))
            .iterator();
    }

    @Override
    public Iterable<Path> dependencies() {
        return () -> Arrays.stream(this.groups)
            .flatMap(group -> StreamSupport.stream(group.dependencies().spliterator(), false))
            .distinct()
            .iterator();
    }
}
