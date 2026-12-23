package filter.statistics;

import filter.claim.Names;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.apache.commons.csv.CSVRecord;

/**
 * The sites that the agent probes in one method body, in the order of the bytecode, each
 * named as a row of a probed run names it, by its kind, its owner, its name, and its
 * descriptor, with the label of every allocation site among them, so that the label of a site
 * can be counted apart for the sites whose allocated class, which the head of an allocation
 * names in place of its owner, belongs to the library.
 *
 * <p>The agent numbers the sites of a class one after another, in the order of the bytecode,
 * when a class loader loads the class, so the sites of one method body usually get consecutive
 * numbers from a base that differs from run to run and from loader to loader. A row of an
 * allocation names only the class it allocates, so when the body allocates that class at
 * several sites whose labels differ, each of these sites gives the row a possible base. A base
 * holds when at least one other row of the body falls inside the numbers that it spans and
 * every row there names the site at its place. The numbers of one load never overlap those of
 * another, so rows of another load stay outside. The row takes the label of the sites whose
 * base holds, and stays unmatched when no base holds or the labels still differ.</p>
 *
 * <p>The agent counts sites under one lock for each site, not for each class, so when two
 * threads load two classes at once their numbers may interleave and leave gaps in a body. A row
 * of such a body then usually stays unmatched, since the rows around it no longer fit, but a
 * row whose window holds only rows that happen to fit may take the label of a wrong site of the
 * same class.</p>
 */
public final class ProbedBody {

    private final List<String> heads;

    private final Map<Integer, Disposal> labels;

    public ProbedBody(final List<String> heads, final Map<Integer, Disposal> labels) {
        this.heads = heads;
        this.labels = labels;
    }

    long count(final Disposal label) {
        return this.labels.values().stream().filter(label::equals).count();
    }

    long count(final Disposal label, final Names names) {
        return this.labels.entrySet().stream()
            .filter(entry -> label.equals(entry.getValue()))
            .filter(entry -> names.covers(this.heads.get(entry.getKey()).split(",", -1)[1]))
            .count();
    }

    long allocations() {
        return this.labels.size();
    }

    Optional<Disposal> label(final CSVRecord row, final Collection<CSVRecord> group) {
        final List<Integer> places = this.places(this.head(row));
        Set<Disposal> found = places.stream().map(this.labels::get).collect(Collectors.toSet());
        if (found.size() > 1) {
            found = places.stream()
                .filter(place -> this.fits(Long.parseLong(row.get("site")) - place, row, group))
                .map(this.labels::get)
                .collect(Collectors.toSet());
        }
        Optional<Disposal> label = Optional.empty();
        if (found.size() == 1) {
            label = Optional.of(found.iterator().next());
        }
        return label;
    }

    private boolean fits(final long base, final CSVRecord row, final Collection<CSVRecord> group) {
        final List<CSVRecord> inside = group.stream()
            .filter(other -> Long.parseLong(other.get("site")) - base >= 0)
            .filter(other -> Long.parseLong(other.get("site")) - base < this.heads.size())
            .collect(Collectors.toList());
        return inside.stream().anyMatch(other -> !other.get("site").equals(row.get("site")))
            && inside.stream().allMatch(
                other -> this.heads.get((int) (Long.parseLong(other.get("site")) - base)).equals(this.head(other))
            );
    }

    private List<Integer> places(final String head) {
        return IntStream.range(0, this.heads.size())
            .filter(place -> this.heads.get(place).equals(head))
            .boxed()
            .collect(Collectors.toList());
    }

    private String head(final CSVRecord row) {
        return String.format(
            "%s,%s,%s,%s", row.get("kind"), row.get("owner"), row.get("name"), row.get("descriptor")
        );
    }
}
