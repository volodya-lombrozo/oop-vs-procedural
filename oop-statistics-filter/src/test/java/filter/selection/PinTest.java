package filter.selection;

import java.io.IOException;
import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class PinTest {

    @Test
    void asksForDayOfItsCommit() throws IOException {
        final LocalDate day = LocalDate.ofEpochDay(ThreadLocalRandom.current().nextLong(15_000, 20_000));
        try (FakeGitHub fake = new FakeGitHub(
            "/repos/ŵ/ļist/commits/ƈ0ffee",
            String.format(
                "{\"sha\":\"ƈ0ffee\",\"commit\":{\"author\":{\"date\":\"2001-01-01T00:00:00Z\"},\"committer\":{\"date\":\"%sT21:07:55Z\"}}}",
                day
            )
        )) {
            fake.start();
            MatcherAssert.assertThat(
                "does not tell its commit with the day when it was committed",
                new Pin("ŵ/ļist", "ƈ0ffee").answer(new GitHub(fake.base(), "")),
                Matchers.contains("ƈ0ffee", day.toString())
            );
        }
    }
}
