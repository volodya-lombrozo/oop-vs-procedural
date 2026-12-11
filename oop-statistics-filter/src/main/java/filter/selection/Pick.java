package filter.selection;

import filter.Application;
import filter.statistics.Lines;
import java.util.Arrays;
import java.util.List;
import org.apache.commons.csv.CSVRecord;

/**
 * Framework that we picked by hand for the study, with its repository on GitHub, the site
 * that a curated list would link to, and its sources at the version that we profiled,
 * which measures itself against the criteria of the paper by the snapshot of GitHub, and
 * asks the API of GitHub for its row of a new snapshot.
 */
public final class Pick {

    private final String name;

    private final String repo;

    private final String site;

    private final Application sources;

    public Pick(final String name, final String repo, final String site, final Application sources) {
        this.name = name;
        this.repo = repo;
        this.site = site;
        this.sources = sources;
    }

    public List<String> cells(final Listing listing, final Snapshot snapshot) {
        final CSVRecord row = snapshot.row(this.repo);
        return Arrays.asList(
            this.name,
            row.get("Stars"),
            row.get("Forks"),
            String.valueOf(new Lines(this.sources.path()).count()),
            row.get("Created"),
            String.valueOf(listing.lists(this.site) || listing.lists(String.format("github.com/%s", this.repo))),
            row.get("Fetched"),
            row.get("Pinned")
        );
    }

    public List<String> answer(final GitHub github) {
        final RepoJson json = new RepoJson(github.page(String.format("/repos/%s", this.repo)).text());
        return Arrays.asList(
            this.repo,
            String.valueOf(json.stars()),
            String.valueOf(json.forks()),
            json.created().toString()
        );
    }
}
