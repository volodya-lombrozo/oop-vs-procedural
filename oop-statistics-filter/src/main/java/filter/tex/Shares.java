package filter.tex;

/**
 * Shares of one CSV by library, looked up by the name of the library, so that a row of
 * declarations meets the rows of executed calls and of call sites of the same library.
 * Each share sums as many columns as the CSV holds for one prefix, one unless told otherwise.
 */
final class Shares {

    private final Iterable<Library> libraries;

    private final int width;

    Shares(final Iterable<Library> libraries) {
        this(libraries, 1);
    }

    Shares(final Iterable<Library> libraries, final int width) {
        this.libraries = libraries;
        this.width = width;
    }

    double share(final String name, final String prefix) {
        for (final Library library : this.libraries) {
            if (library.name().equals(name)) {
                return library.share(prefix, this.width);
            }
        }
        throw new IllegalStateException(
            String.format("There is no row for the library '%s'", name)
        );
    }
}
