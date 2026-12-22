package filter.statistics;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.apache.commons.csv.CSVRecord;
import org.json.JSONWriter;

/**
 * One allocation site of a library that ran in the probed runs, named by the class and the
 * method that hold it and by the class whose object it allocates, with the rows of the runs
 * that counted its allocations and the calls made on objects of that class, and with the code
 * of the library, which gives a reader the source behind it.
 *
 * <p>The calls come from every site of the runs whose receiver was an object of the class,
 * so they tell what the program did with objects of the class, not with the objects of this
 * site alone, since a probed run does not follow single objects. For the same reason the
 * objects of the class that every caller allocated, inside the library or not, are counted
 * next to the allocations of this site, so that a reader can set the calls against them. The
 * keys say which count covers the site and which the class.</p>
 */
public final class Site implements Comparable<Site> {

    private final String title;

    private final List<String> place;

    private final List<CSVRecord> rows;

    private final Code code;

    public Site(final String title, final List<String> place, final List<CSVRecord> rows, final Code code) {
        this.title = title;
        this.place = place;
        this.rows = rows;
        this.code = code;
    }

    public Optional<Case> context() {
        return this.code.type(this.place.get(2)).flatMap(
            type -> this.code.allocation(this.place.get(0), this.place.get(1), this.place.get(2))
                .map(member -> new Case(this, type, member))
        );
    }

    public void print(final JSONWriter json) {
        final Map<String, Long> calls = new TreeMap<>();
        this.rows.stream()
            .filter(row -> !"new".equals(row.get("kind")))
            .forEach(row -> calls.merge(row.get("name") + row.get("descriptor"), Long.parseLong(row.get("calls")), Long::sum));
        json.key("library").value(this.title)
            .key("class").value(this.place.get(2))
            .key("caller").value(this.place.get(0))
            .key("method").value(this.place.get(1))
            .key("site-allocations").value(
                this.rows.stream()
                    .filter(row -> "new".equals(row.get("kind")))
                    .filter(row -> this.place.get(0).equals(row.get("caller")) && this.place.get(1).equals(row.get("method")))
                    .mapToLong(row -> Long.parseLong(row.get("calls"))).sum()
            )
            .key("class-objects").value(
                this.rows.stream().filter(row -> "new".equals(row.get("kind")))
                    .mapToLong(row -> Long.parseLong(row.get("calls"))).sum()
            )
            .key("class-calls").array();
        calls.forEach((method, count) -> json.object().key("method").value(method).key("calls").value(count).endObject());
        json.endArray();
    }

    @Override
    public int compareTo(final Site other) {
        return this.key().compareTo(other.key());
    }

    @Override
    public boolean equals(final Object other) {
        return this == other || other instanceof Site && this.key().equals(((Site) other).key());
    }

    @Override
    public int hashCode() {
        return this.key().hashCode();
    }

    private String key() {
        return String.format("%s,%s", this.title, String.join(",", this.place));
    }
}
