package filter.selection;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.json.JSONObject;

/**
 * Repository as the REST API of GitHub describes it in JSON: its stars, its forks, and
 * the day when it was created.
 */
public final class RepoJson {

    private final String json;

    public RepoJson(final String json) {
        this.json = json;
    }

    public long stars() {
        return new JSONObject(this.json).getLong("stargazers_count");
    }

    public long forks() {
        return new JSONObject(this.json).getLong("forks_count");
    }

    public LocalDate created() {
        return OffsetDateTime.parse(new JSONObject(this.json).getString("created_at")).toLocalDate();
    }
}
