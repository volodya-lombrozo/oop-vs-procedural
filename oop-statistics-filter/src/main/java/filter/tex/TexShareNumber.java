package filter.tex;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * One number of the measured runs, found by its name, that the paper inputs in its text:
 * the mean, the smallest, or the largest value of a share column across all rows of a CSV,
 * or the value of a share column in one row.
 * A name joins the scope of the CSV, such as "dispatch", either the name of the column or
 * the name of the row and the name of the column, and the statistic, all in lower case with
 * dashes instead of spaces, such as "dispatch-one-receiver-mean".
 */
public final class TexShareNumber implements Tex {

    private final Iterable<Library> rows;

    private final String scope;

    private final String name;

    public TexShareNumber(final Iterable<Library> rows, final String scope, final String name) {
        this.rows = rows;
        this.scope = scope;
        this.name = name;
    }

    @Override
    public String text() {
        final List<Library> all = StreamSupport.stream(this.rows.spliterator(), false)
            .collect(Collectors.toList());
        final Map<String, Double> numbers = new LinkedHashMap<>(0);
        final Function<String, String> slug = text -> text.toLowerCase(Locale.ROOT).replace(' ', '-');
        for (final String column : all.get(0).shares().keySet()) {
            numbers.put(
                String.format("%s-%s-mean", this.scope, slug.apply(column)),
                all.stream().mapToDouble(row -> row.share(column)).average().getAsDouble()
            );
            numbers.put(
                String.format("%s-%s-min", this.scope, slug.apply(column)),
                all.stream().mapToDouble(row -> row.share(column)).min().getAsDouble()
            );
            numbers.put(
                String.format("%s-%s-max", this.scope, slug.apply(column)),
                all.stream().mapToDouble(row -> row.share(column)).max().getAsDouble()
            );
            all.forEach(
                row -> numbers.put(
                    String.format("%s-%s-%s", this.scope, slug.apply(row.name()), slug.apply(column)),
                    row.share(column)
                )
            );
        }
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' in the %s CSV", this.name, this.scope)
            );
        }
        return String.format(Locale.ROOT, "%.1f%%%n", numbers.get(this.name));
    }
}
