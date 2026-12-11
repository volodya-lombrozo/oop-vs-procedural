package filter.tex;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * One number of the measured runs, found by its name, that the paper inputs in its text:
 * the mean, the smallest, the largest, or the second largest value of a share column across
 * all rows of a CSV, or the value of a share column in one row.
 * A name joins the scope of the CSV, such as "dispatch", either the name of the column or
 * the name of the row and the name of the column, and the statistic, all in lower case with
 * dashes instead of spaces, such as "dispatch-one-receiver-mean"; "runner-up" names the
 * second largest value.
 * The statistic "max-name" stands for the name of the row that holds the largest value, so
 * that the paper never names a library by hand.
 * The statistic "positive" counts the rows whose value lies above zero as the paper prints it,
 * with one digit after the point, so that the count agrees with the table, and "spread" is the
 * widest distance between the smallest and the largest value of a row over its runs, which
 * exists only when every row ran at least twice.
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
        final Map<String, String> numbers = new LinkedHashMap<>(0);
        final Function<String, String> slug = text -> text.toLowerCase(Locale.ROOT).replace(' ', '-');
        final Function<Double, String> brief = share -> String.format(Locale.ROOT, "%.1f", share);
        for (final String column : all.get(0).shares().keySet()) {
            numbers.put(
                String.format("%s-%s-mean", this.scope, slug.apply(column)),
                brief.apply(all.stream().mapToDouble(row -> row.share(column)).average().getAsDouble())
            );
            numbers.put(
                String.format("%s-%s-min", this.scope, slug.apply(column)),
                brief.apply(all.stream().mapToDouble(row -> row.share(column)).min().getAsDouble())
            );
            numbers.put(
                String.format("%s-%s-max", this.scope, slug.apply(column)),
                brief.apply(all.stream().mapToDouble(row -> row.share(column)).max().getAsDouble())
            );
            numbers.put(
                String.format("%s-%s-max-name", this.scope, slug.apply(column)),
                all.stream().max(Comparator.comparingDouble(row -> row.share(column))).get().name()
            );
            all.stream()
                .map(row -> row.share(column))
                .sorted(Comparator.reverseOrder())
                .skip(1L)
                .findFirst()
                .ifPresent(
                    share -> numbers.put(
                        String.format("%s-%s-runner-up", this.scope, slug.apply(column)),
                        brief.apply(share)
                    )
                );
            numbers.put(
                String.format("%s-%s-positive", this.scope, slug.apply(column)),
                String.valueOf(
                    all.stream()
                        .filter(row -> Double.parseDouble(brief.apply(row.share(column))) > 0.0)
                        .count()
                )
            );
            if (all.stream().allMatch(row -> row.runs() > 1)) {
                numbers.put(
                    String.format("%s-%s-spread", this.scope, slug.apply(column)),
                    brief.apply(
                        all.stream().mapToDouble(row -> row.high(column) - row.low(column)).max().getAsDouble()
                    )
                );
            }
            all.forEach(
                row -> numbers.put(
                    String.format("%s-%s-%s", this.scope, slug.apply(row.name()), slug.apply(column)),
                    brief.apply(row.share(column))
                )
            );
        }
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' in the %s CSV", this.name, this.scope)
            );
        }
        return String.format("%s%%%n", numbers.get(this.name));
    }
}
