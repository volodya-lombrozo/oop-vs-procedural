package filter.statistics;

import filter.Application;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * The instance methods with a body that the classes of a library compile, labelled as their
 * bytecode tells, except that every method of a class that no production source of the library
 * declares is unsourced, so that the methods count the same code as the declarations that the
 * sources give.
 *
 * <p>{@link UnsourcedClasses} tells which classes have no production source, and rejects a
 * library whose production sources declare none of its classes. The labels of the other methods
 * come from all classes, the unsourced ones included, since a generated class may still override
 * a method that a developer wrote.</p>
 */
public final class SourcedMethods {

    private final SelflessMethods origin;

    private final Iterable<Path> jars;

    private final Application sources;

    public SourcedMethods(final SelflessMethods origin, final Iterable<Path> jars, final Application sources) {
        this.origin = origin;
        this.jars = jars;
        this.sources = sources;
    }

    public Map<String, Selflessness> methods() {
        final Set<String> unsourced = new UnsourcedClasses(this.jars, this.sources.path()).names();
        final Map<String, Selflessness> all = new HashMap<>(this.origin.methods());
        all.replaceAll(
            (signature, label) -> {
                final Selflessness found;
                if (unsourced.contains(new Owner(signature).name())) {
                    found = Selflessness.UNSOURCED;
                } else {
                    found = label;
                }
                return found;
            }
        );
        return all;
    }
}
