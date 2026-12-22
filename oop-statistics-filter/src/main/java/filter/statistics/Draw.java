package filter.statistics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * The cases drawn at random from the allocation sites of one program, with a fixed seed, up to
 * a quota, so that the same sites and the same seed always give the same cases.
 *
 * <p>The sites are put in the order of their names and shuffled with the seed, and then taken
 * one by one until the quota fills or the sites run out. A site whose source the libraries do
 * not hold gives no case and is skipped, so the cases are a uniform sample of the sites that
 * have a source. Every site that the draw looked at stays in the list, a skipped one as an
 * empty case, so that the number of skipped sites can be reported.</p>
 */
public final class Draw {

    private final Iterable<Site> sites;

    private final long seed;

    private final int quota;

    public Draw(final Iterable<Site> sites, final long seed, final int quota) {
        this.sites = sites;
        this.seed = seed;
        this.quota = quota;
    }

    public List<Optional<Case>> cases() {
        final List<Site> all = StreamSupport.stream(this.sites.spliterator(), false)
            .sorted()
            .collect(Collectors.toList());
        Collections.shuffle(all, new Random(this.seed));
        final List<Optional<Case>> cases = new ArrayList<>(0);
        int found = 0;
        for (int idx = 0; idx < all.size() && found < this.quota; ++idx) {
            final Optional<Case> drawn = all.get(idx).context();
            cases.add(drawn);
            if (drawn.isPresent()) {
                found += 1;
            }
        }
        return cases;
    }
}
