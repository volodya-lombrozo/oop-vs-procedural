package filter.workload;

import filter.CSV;
import java.io.IOException;
import java.io.Reader;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;

/**
 * The methods that the agent counted in the runs of one program, each named by its class,
 * its name, and its descriptor, with the number of times the program entered it in a run,
 * averaged over the runs.
 * A class that two class loaders loaded lists its methods twice in a run, and their calls add up.
 */
public final class Profile {

    private final Iterable<CSV> runs;

    public Profile(final CSV run) {
        this(Collections.singletonList(run));
    }

    public Profile(final Iterable<CSV> runs) {
        this.runs = runs;
    }

    public long methods() {
        return Math.round(this.all().stream().mapToLong(Map::size).average().getAsDouble());
    }

    public long calls(final String method) {
        return Math.round(
            this.all().stream()
                .mapToLong(
                    run -> {
                        if (!run.containsKey(method)) {
                            throw new IllegalStateException(
                                String.format("A run of the profile does not list the method %s", method)
                            );
                        }
                        return run.get(method);
                    }
                )
                .average()
                .getAsDouble()
        );
    }

    public Map<String, Long> counts() {
        final List<Map<String, Long>> all = this.all();
        return all.stream()
            .flatMap(run -> run.entrySet().stream())
            .collect(Collectors.groupingBy(Map.Entry::getKey, Collectors.summingLong(Map.Entry::getValue)))
            .entrySet().stream()
            .collect(
                Collectors.toMap(
                    Map.Entry::getKey,
                    entry -> Math.round(entry.getValue() / (double) all.size())
                )
            );
    }

    private List<Map<String, Long>> all() {
        final List<Map<String, Long>> all = StreamSupport.stream(this.runs.spliterator(), false)
            .map(Profile::counts)
            .collect(Collectors.toList());
        if (all.isEmpty()) {
            throw new IllegalStateException("The profile has no runs to read");
        }
        return all;
    }

    private static Map<String, Long> counts(final CSV run) {
        try (Reader reader = run.reader();
            CSVParser parser = CSVFormat.RFC4180.withFirstRecordAsHeader().parse(reader)) {
            return parser.getRecords().stream().collect(
                Collectors.toMap(
                    record -> String.format(
                        "%s.%s%s", record.get("class"), record.get("method"), record.get("descriptor")
                    ),
                    record -> Long.parseLong(record.get("calls")),
                    Long::sum
                )
            );
        } catch (final IOException ex) {
            throw new IllegalStateException("Cannot read a run of the profile", ex);
        }
    }
}
