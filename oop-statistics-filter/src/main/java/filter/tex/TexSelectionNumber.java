package filter.tex;

import filter.CSV;
import filter.selection.Criteria;
import java.io.IOException;
import java.io.Reader;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * One fact about the picked frameworks, found by its name, that the paper inputs in its
 * text: how many there are, the day of the pinned curated list, the day of the first
 * profile that we recorded, the day when GitHub gave their stars and forks, or the
 * frameworks that fail one criterion.
 */
public final class TexSelectionNumber implements Tex {

    private final CSV csv;

    private final Criteria criteria;

    private final String name;

    public TexSelectionNumber(final CSV csv, final Criteria criteria, final String name) {
        this.csv = csv;
        this.criteria = criteria;
        this.name = name;
    }

    @Override
    public String text() {
        final List<CSVRecord> all;
        try (Reader reader = this.csv.reader();
            CSVParser parser = CSVFormat.RFC4180.withFirstRecordAsHeader().parse(reader)) {
            all = parser.getRecords();
        } catch (final IOException ex) {
            throw new IllegalStateException("Cannot read the CSV of the picked frameworks", ex);
        }
        final DateTimeFormatter day = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
        final Map<String, Supplier<String>> numbers = new LinkedHashMap<>(0);
        numbers.put("count", () -> String.valueOf(all.size()));
        numbers.put("pinned", () -> LocalDate.parse(all.get(0).get("Pinned")).format(day));
        numbers.put("fetched", () -> LocalDate.parse(all.get(0).get("Fetched")).format(day));
        numbers.put("profiled", () -> LocalDate.parse(all.get(0).get("Profiled")).format(day));
        Arrays.asList("stars", "forks", "lines", "age", "listed").forEach(
            criterion -> numbers.put(
                String.format("fails-%s", criterion),
                () -> {
                    final List<String> names = all.stream()
                        .filter(record -> this.criteria.fails(criterion, record))
                        .map(record -> record.get("Framework"))
                        .collect(Collectors.toList());
                    final String result;
                    if (names.isEmpty()) {
                        result = "none";
                    } else if (names.size() == 1) {
                        result = names.get(0);
                    } else {
                        result = String.format(
                            "%s and %s",
                            String.join(", ", names.subList(0, names.size() - 1)),
                            names.get(names.size() - 1)
                        );
                    }
                    return result;
                }
            )
        );
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no fact '%s' about the picked frameworks", this.name)
            );
        }
        return String.format("%s%%%n", numbers.get(this.name).get());
    }
}
