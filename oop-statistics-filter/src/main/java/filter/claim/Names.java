package filter.claim;

import java.util.Arrays;

/**
 * The packages and the single classes that belong to one library, named in full.
 *
 * <p>A package, a class, or a method belongs to the library when its full name is one of
 * these names or continues one of them after a dot or a dollar sign. A named package thus
 * brings its subpackages and their classes, and a named class brings its methods and the
 * classes nested in it, while a name that only starts with the same letters, such as that
 * of a sibling class, stays out. The executed calls, the declarations, and the call sites
 * of a library all ask this one object, so that they count the same classes. A proxy that
 * the JDK generates stays out even in a named package, since it belongs to no library.
 * A name that is empty or ends with a dot would cover nothing, so the object rejects it
 * when asked.</p>
 */
public final class Names {

    private final String[] all;

    public Names(final String... all) {
        this.all = all.clone();
    }

    public boolean covers(final String name) {
        Arrays.stream(this.all)
            .filter(prefix -> prefix.isEmpty() || prefix.endsWith("."))
            .findFirst()
            .ifPresent(
                prefix -> {
                    throw new IllegalArgumentException(
                        String.format("The name '%s' is empty or ends with a dot, so it covers nothing", prefix)
                    );
                }
            );
        return !new Origin(name).proxy() && Arrays.stream(this.all).anyMatch(
            prefix -> name.equals(prefix) || name.startsWith(prefix + ".") || name.startsWith(prefix + "$")
        );
    }
}
