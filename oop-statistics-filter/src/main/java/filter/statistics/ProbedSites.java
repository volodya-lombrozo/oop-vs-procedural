package filter.statistics;

import filter.claim.Names;
import filter.runs.Run;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.apache.commons.csv.CSVRecord;

/**
 * The allocation sites of one library that the probed runs of its program saw allocate an
 * object of a class of the same library, in the order of their names, each with the rows
 * of all runs that tell how many objects it allocated, how many objects of its class all sites
 * allocated, and which calls the runs made on objects of its class.
 *
 * <p>A row of a probed run names a site by the class and the method that hold it and by the
 * class that it allocates, and its number changes from run to run, so the rows of several runs
 * with the same three names make one site. A method that allocates the class at several places
 * thus makes one site too. A site of a class outside the library, such as one of the JDK, has no
 * source among the sources of the library, and the object of such a class is not one that the
 * programmers of the library chose to design, so it stays out.</p>
 */
public final class ProbedSites implements Iterable<Site> {

    private final String title;

    private final Iterable<Run> runs;

    private final Code code;

    private final String[] filters;

    public ProbedSites(final String title, final Iterable<Run> runs, final Code code, final String... filters) {
        this.title = title;
        this.runs = runs;
        this.code = code;
        this.filters = filters.clone();
    }

    @Override
    public Iterator<Site> iterator() {
        final Names names = new Names(this.filters);
        final List<CSVRecord> rows = StreamSupport.stream(this.runs.spliterator(), false)
            .flatMap(run -> run.sites().stream())
            .collect(Collectors.toList());
        final Map<String, List<CSVRecord>> calls = rows.stream()
            .filter(row -> "virtual".equals(row.get("kind")) || "interface".equals(row.get("kind")))
            .collect(Collectors.groupingBy(row -> row.get("receiver")));
        final Map<String, List<CSVRecord>> made = rows.stream()
            .filter(row -> "new".equals(row.get("kind")))
            .collect(Collectors.groupingBy(row -> row.get("owner")));
        final Map<List<String>, List<CSVRecord>> sites = rows.stream()
            .filter(row -> "new".equals(row.get("kind")))
            .filter(row -> names.covers(row.get("caller")) && names.covers(row.get("owner")))
            .filter(row -> Long.parseLong(row.get("calls")) > 0L)
            .collect(
                Collectors.groupingBy(
                    row -> Arrays.asList(row.get("caller"), row.get("method"), row.get("owner")),
                    () -> new TreeMap<>((left, right) -> String.join(",", left).compareTo(String.join(",", right))),
                    Collectors.toList()
                )
            );
        return sites.entrySet().stream()
            .map(
                site -> {
                    final List<CSVRecord> all = new ArrayList<>(made.get(site.getKey().get(2)));
                    all.addAll(calls.getOrDefault(site.getKey().get(2), new ArrayList<>(0)));
                    return new Site(this.title, site.getKey(), all, this.code);
                }
            )
            .collect(Collectors.toList())
            .iterator();
    }
}
