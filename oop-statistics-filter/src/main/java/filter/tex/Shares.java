package filter.tex;

/**
 * Shares of one CSV by library, looked up by the name of the library, so that a row of
 * declarations meets the rows of executed calls and of call sites of the same library.
 */
final class Shares {

    private final Iterable<Library> libraries;

    Shares(final Iterable<Library> libraries) {
        this.libraries = libraries;
    }

    double share(final String name, final String prefix) {
        for (final Library library : this.libraries) {
            if (library.name().equals(name)) {
                return library.share(prefix);
            }
        }
        throw new IllegalStateException(
            String.format("There is no row for the library '%s'", name)
        );
    }
}
