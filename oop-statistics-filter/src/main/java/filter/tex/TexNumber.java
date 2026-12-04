package filter.tex;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * One number from the libraries CSV, found by its name, that the paper inputs in its text.
 */
public final class TexNumber implements Tex {

    private final Iterable<Library> libraries;

    private final String name;

    public TexNumber(final Iterable<Library> libraries, final String name) {
        this.libraries = libraries;
        this.name = name;
    }

    @Override
    public String text() {
        final List<Library> all = StreamSupport.stream(this.libraries.spliterator(), false)
            .collect(Collectors.toList());
        final Map<String, String> kinds = new LinkedHashMap<>(0);
        kinds.put("static", "Static");
        kinds.put("instance", "Instance");
        kinds.put("constructors", "Constructors");
        kinds.put("other", "Not Found");
        final Map<String, String> numbers = new LinkedHashMap<>(0);
        numbers.put("libraries-count", String.valueOf(all.size()));
        kinds.forEach(
            (kind, prefix) -> {
                numbers.put(
                    String.format("mean-%s", kind),
                    String.format(
                        Locale.ROOT,
                        "%.1f",
                        all.stream().mapToDouble(lib -> lib.share(prefix)).average().getAsDouble()
                    )
                );
                all.forEach(
                    lib -> numbers.put(
                        String.format(
                            "%s-%s",
                            lib.name().toLowerCase(Locale.ROOT).replace(' ', '-'),
                            kind
                        ),
                        String.format(Locale.ROOT, "%.2f", lib.share(prefix))
                    )
                );
            }
        );
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' in the libraries CSV", this.name)
            );
        }
        return String.format("%s%%%n", numbers.get(this.name));
    }
}
