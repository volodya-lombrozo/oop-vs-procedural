package filter.tex;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVRecord;

/**
 * Aggregated method statistics of one framework, as its rows of a CSV, one row for each run:
 * its shares and its counts are the averages over the runs, and its peak is the largest
 * count of one column in a run, which is zero only when the count is zero in every run.
 * A share or a count sums the columns whose names start with a prefix, and the library
 * refuses a prefix or a column that one of its rows lacks, since the sum of no columns
 * would be a zero that nobody measured.
 */
public final class Library {

    private final List<CSVRecord> records;

    public Library(final List<CSVRecord> records) {
        this.records = records;
    }

    public String name() {
        return this.records.get(0).get("Application");
    }

    public int runs() {
        return this.records.size();
    }

    public double share(final String prefix) {
        return this.records.stream().mapToDouble(this.part(prefix)).average().getAsDouble();
    }

    public double low(final String prefix) {
        return this.records.stream().mapToDouble(this.part(prefix)).min().getAsDouble();
    }

    public double high(final String prefix) {
        return this.records.stream().mapToDouble(this.part(prefix)).max().getAsDouble();
    }

    public long count(final String prefix) {
        return Math.round(
            this.records.stream()
                .mapToLong(
                    record -> this.found(
                        record.toMap().entrySet().stream()
                            .filter(entry -> !entry.getKey().endsWith(", %"))
                            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)),
                        prefix,
                        "count"
                    ).stream().mapToLong(Long::parseLong).sum()
                )
                .average()
                .getAsDouble()
        );
    }

    public long peak(final String column) {
        return this.records.stream()
            .mapToLong(
                record -> {
                    if (!record.isSet(column)) {
                        throw new IllegalStateException(
                            String.format("The library '%s' has no count column '%s'", this.name(), column)
                        );
                    }
                    return Long.parseLong(record.get(column));
                }
            )
            .max()
            .getAsLong();
    }

    public long calls() {
        return this.count("Total");
    }

    public Map<String, Double> shares() {
        final Map<String, Double> shares = new LinkedHashMap<>(0);
        this.columns(this.records.get(0)).keySet().forEach(
            column -> shares.put(
                column,
                this.records.stream()
                    .mapToDouble(record -> this.columns(record).get(column))
                    .average()
                    .getAsDouble()
            )
        );
        return shares;
    }

    private ToDoubleFunction<CSVRecord> part(final String prefix) {
        return record -> this.found(this.columns(record), prefix, "share").stream()
            .mapToDouble(Double::doubleValue)
            .sum();
    }

    private <T> List<T> found(final Map<String, T> columns, final String prefix, final String kind) {
        final List<T> cells = columns.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith(prefix))
            .map(Map.Entry::getValue)
            .collect(Collectors.toList());
        if (cells.isEmpty()) {
            throw new IllegalStateException(
                String.format(
                    "The library '%s' has no %s column that starts with '%s'", this.name(), kind, prefix
                )
            );
        }
        return cells;
    }

    private Map<String, Double> columns(final CSVRecord record) {
        return record.toMap().entrySet().stream()
            .filter(entry -> entry.getKey().endsWith(", %"))
            .collect(
                Collectors.toMap(
                    entry -> entry.getKey().substring(0, entry.getKey().length() - 3),
                    entry -> Double.parseDouble(entry.getValue()),
                    (first, second) -> first,
                    LinkedHashMap::new
                )
            );
    }
}
