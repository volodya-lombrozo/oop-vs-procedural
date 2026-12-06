package filter.selection;

import filter.Application;
import filter.statistics.Lines;
import java.net.URI;
import java.util.Arrays;
import java.util.List;

/**
 * Framework that we picked by hand for the study, with its repository on GitHub, the site
 * that a curated list would link to, and its sources at the version that we profiled,
 * which measures itself against the criteria of the paper.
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

    public List<String> cells(final Listing listing, final String token) {
        final RepoJson json = new RepoJson(
            new Page(URI.create(String.format("https://api.github.com/repos/%s", this.repo)), token).text()
        );
        return Arrays.asList(
            this.name,
            String.valueOf(json.stars()),
            String.valueOf(json.forks()),
            String.valueOf(new Lines(this.sources.path()).count()),
            json.created().toString(),
            String.valueOf(listing.lists(this.site) || listing.lists(String.format("github.com/%s", this.repo)))
        );
    }
}
