package filter.tex;

/**
 * Shares of executed calls by library, looked up by the name of the library.
 */
final class Executed {

    private final Iterable<Library> libraries;

    Executed(final Iterable<Library> libraries) {
        this.libraries = libraries;
    }

    double share(final String name, final String prefix) {
        for (final Library library : this.libraries) {
            if (library.name().equals(name)) {
                return library.share(prefix);
            }
        }
        throw new IllegalStateException(
            String.format("The library '%s' has declarations but no executed calls", name)
        );
    }
}
