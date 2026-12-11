package filter.tex;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * The fewest distinct methods of a library that its program must enter in a traced run, on
 * average over the runs, for the study to keep the library, since the shares of a library
 * that enters fewer methods rest on the few of them that lie on the path of a request.
 * The floor of the study is fifty methods, which we chose by hand.
 */
public final class Floor {

    private final Iterable<Library> executed;

    private final long methods;

    public Floor(final Iterable<Library> executed) {
        this(executed, 50L);
    }

    public Floor(final Iterable<Library> executed, final long methods) {
        this.executed = executed;
        this.methods = methods;
    }

    public long methods() {
        return this.methods;
    }

    public List<Library> kept() {
        return StreamSupport.stream(this.executed.spliterator(), false)
            .filter(lib -> this.entered(lib) >= this.methods)
            .collect(Collectors.toList());
    }

    public List<Library> dropped() {
        return StreamSupport.stream(this.executed.spliterator(), false)
            .filter(lib -> this.entered(lib) < this.methods)
            .collect(Collectors.toList());
    }

    public List<Library> kept(final Iterable<Library> origin) {
        final List<String> known = StreamSupport.stream(this.executed.spliterator(), false)
            .map(Library::name)
            .collect(Collectors.toList());
        final List<String> names = this.kept().stream().map(Library::name).collect(Collectors.toList());
        final List<Library> all = StreamSupport.stream(origin.spliterator(), false)
            .collect(Collectors.toList());
        all.stream().filter(lib -> !known.contains(lib.name())).findFirst().ifPresent(
            lib -> {
                throw new IllegalStateException(
                    String.format("No traced run counted the methods of the library '%s'", lib.name())
                );
            }
        );
        return all.stream().filter(lib -> names.contains(lib.name())).collect(Collectors.toList());
    }

    private long entered(final Library library) {
        final long entered = library.count("Distinct Methods");
        if (entered == 0L) {
            throw new IllegalStateException(
                String.format("The traced runs entered no method of the library '%s'", library.name())
            );
        }
        return entered;
    }
}
