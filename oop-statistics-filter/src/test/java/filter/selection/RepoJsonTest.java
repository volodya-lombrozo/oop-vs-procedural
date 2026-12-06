package filter.selection;

import java.time.LocalDate;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class RepoJsonTest {

    @Test
    void readsStars() {
        final long stars = new Random().nextInt(90_000);
        MatcherAssert.assertThat(
            "does not read the stars of the repository",
            new RepoJson(
                String.format(
                    "{\"full_name\":\"ŵ/ŷ\",\"stargazers_count\":%d,\"forks_count\":3,\"created_at\":\"2011-08-15T19:39:13Z\"}",
                    stars
                )
            ).stars(),
            Matchers.equalTo(stars)
        );
    }

    @Test
    void readsForks() {
        final long forks = new Random().nextInt(40_000);
        MatcherAssert.assertThat(
            "does not read the forks of the repository",
            new RepoJson(
                String.format(
                    "{\"stargazers_count\":7,\"forks_count\":%d,\"created_at\":\"2009-05-21T01:00:00Z\"}",
                    forks
                )
            ).forks(),
            Matchers.equalTo(forks)
        );
    }

    @Test
    void readsCreationDay() {
        MatcherAssert.assertThat(
            "does not read the day when the repository was created",
            new RepoJson(
                "{\"stargazers_count\":1,\"forks_count\":2,\"created_at\":\"2014-12-31T23:59:59Z\"}"
            ).created(),
            Matchers.equalTo(LocalDate.of(2014, 12, 31))
        );
    }
}
