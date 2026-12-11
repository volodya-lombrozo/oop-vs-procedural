package filter.maven;

import java.nio.file.Path;

/**
 * The JARs of the modules that make up one library, which also know the JARs that
 * these modules depend on.
 */
public interface Modules extends Iterable<Path> {

    Iterable<Path> dependencies();
}
