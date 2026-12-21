package filter.statistics;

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
 * descriptor, with the label of every allocation site among them.
 *
 * <p>The agent numbers the sites of a class one after another, in the order of the bytecode,
 * when a class loader loads the class, so the sites of one method body get consecutive
 * numbers from a base that differs from run to run and from loader to loader. A row of an
 * allocation names only the class it allocates, so when the body allocates that class at
 * several sites whose labels differ, another row of the same body whose name fits only one
 * site tells the base, and the base tells which site the row is. Since the numbers of one
 * load never overlap those of another, a base from another load never fits. A row that no
 * base settles stays unmatched.</p>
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

    long allocations() {
        return this.labels.size();
    }

    Optional<Disposal> label(final CSVRecord row, final Collection<CSVRecord> group) {
        final List<Integer> places = this.places(this.head(row));
        Set<Disposal> found = places.stream().map(this.labels::get).collect(Collectors.toSet());
        if (found.size() > 1) {
            final Set<Long> bases = group.stream()
                .filter(other -> this.places(this.head(other)).size() == 1)
                .map(other -> Long.parseLong(other.get("site")) - this.places(this.head(other)).get(0))
                .collect(Collectors.toSet());
            found = places.stream()
                .filter(place -> bases.contains(Long.parseLong(row.get("site")) - place))
                .map(this.labels::get)
                .collect(Collectors.toSet());
        }
        Optional<Disposal> label = Optional.empty();
        if (found.size() == 1) {
            label = Optional.of(found.iterator().next());
        }
        return label;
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
