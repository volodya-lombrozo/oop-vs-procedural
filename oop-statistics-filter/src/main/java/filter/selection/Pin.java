package filter.selection;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import org.json.JSONObject;

/**
 * Commit at which we pinned the curated list in its repository on GitHub, which asks the
 * API for the day when it was committed.
 */
public final class Pin {

    private final String repo;

    private final String commit;

    public Pin(final String repo, final String commit) {
        this.repo = repo;
        this.commit = commit;
    }

    public List<String> answer(final GitHub github) {
        return Arrays.asList(
            this.commit,
            OffsetDateTime.parse(
                new JSONObject(github.page(String.format("/repos/%s/commits/%s", this.repo, this.commit)).text())
                    .getJSONObject("commit")
                    .getJSONObject("committer")
                    .getString("date")
            ).toLocalDate().toString()
        );
    }
}
