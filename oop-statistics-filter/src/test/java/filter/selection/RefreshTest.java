package filter.selection;

import filter.app.FakeApp;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class RefreshTest {

    @Test
    void printsAnswersOfApi(@TempDir final Path dir) throws IOException {
        final long stars = new Random().nextInt(90_000);
        final LocalDate day = LocalDate.ofEpochDay(ThreadLocalRandom.current().nextLong(20_000, 25_000));
        try (FakeGitHub fake = new FakeGitHub(
            "/repos/ŵ/ä",
            String.format(
                "{\"stargazers_count\":%d,\"forks_count\":3,\"created_at\":\"2009-05-21T01:00:00Z\"}",
                stars
            ),
            "/repos/ŷ/ö",
            "{\"stargazers_count\":11,\"forks_count\":5,\"created_at\":\"2012-03-04T23:59:59Z\"}",
            "/repos/ŵ/ļist/commits/ƈ0ffee",
            "{\"commit\":{\"committer\":{\"date\":\"2023-02-26T21:07:55Z\"}}}"
        )) {
            fake.start();
            MatcherAssert.assertThat(
                "does not print the answers of the API as the rows of the snapshot",
                new Refresh(
                    Arrays.asList(
                        new Pick("Ä", "ŵ/ä", "ä.io", new FakeApp(dir)),
                        new Pick("Ö", "ŷ/ö", "ö.io", new FakeApp(dir))
                    ),
                    new Pin("ŵ/ļist", "ƈ0ffee"),
                    new GitHub(fake.base(), ""),
                    day
                ).text(),
                Matchers.equalTo(
                    String.format(
                        "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,%d,3,2009-05-21,%s,ƈ0ffee,2023-02-26\nŷ/ö,11,5,2012-03-04,%2$s,ƈ0ffee,2023-02-26\n",
                        stars,
                        day
                    )
                )
            );
        }
    }

    @Test
    void failsWhenApiDoesNotFindLaterRepository(@TempDir final Path dir) throws IOException {
        try (FakeGitHub fake = new FakeGitHub(
            "/repos/ŵ/ä",
            "{\"stargazers_count\":7,\"forks_count\":3,\"created_at\":\"2009-05-21T01:00:00Z\"}",
            "/repos/ŵ/ļist/commits/ƈ0ffee",
            "{\"commit\":{\"committer\":{\"date\":\"2023-02-26T21:07:55Z\"}}}"
        )) {
            fake.start();
            final Refresh refresh = new Refresh(
                Arrays.asList(
                    new Pick("Ä", "ŵ/ä", "ä.io", new FakeApp(dir)),
                    new Pick("Ö", "ŷ/ö", "ö.io", new FakeApp(dir))
                ),
                new Pin("ŵ/ļist", "ƈ0ffee"),
                new GitHub(fake.base(), ""),
                LocalDate.of(2026, 11, 30)
            );
            Assertions.assertThrows(
                IllegalStateException.class,
                refresh::text,
                "does not fail when the API does not find a later repository"
            );
        }
    }
}
