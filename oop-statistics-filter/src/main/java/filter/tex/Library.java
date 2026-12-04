package filter.tex;

import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.csv.CSVRecord;

/**
 * Aggregated method statistics of one framework, as a row of the libraries CSV.
 */
public final class Library {

    private final CSVRecord record;

    public Library(final CSVRecord record) {
        this.record = record;
    }

    public String name() {
        return this.record.get("Application");
    }

    public double share(final String prefix) {
        return this.shares().entrySet().stream()
            .filter(entry -> entry.getKey().startsWith(prefix))
            .mapToDouble(Map.Entry::getValue)
            .sum();
    }

    public long count(final String prefix) {
        return this.record.toMap().entrySet().stream()
            .filter(entry -> entry.getKey().startsWith(prefix))
            .filter(entry -> !entry.getKey().endsWith(", %"))
            .mapToLong(entry -> Long.parseLong(entry.getValue()))
            .sum();
    }

    public long calls() {
        return Long.parseLong(this.record.get("Total"));
    }

    public Map<String, Double> shares() {
        final Map<String, Double> shares = new LinkedHashMap<>(0);
        this.record.toMap().entrySet().stream()
            .filter(entry -> entry.getKey().endsWith(", %"))
            .forEach(
                entry -> shares.put(
                    entry.getKey().substring(0, entry.getKey().length() - 3),
                    Double.parseDouble(entry.getValue())
                )
            );
        return shares;
    }
}
