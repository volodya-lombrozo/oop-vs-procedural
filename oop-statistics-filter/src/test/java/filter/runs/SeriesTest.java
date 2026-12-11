package filter.runs;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.StreamSupport;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class SeriesTest {

    @Test
    void readsOnlyRunsThatBuildAskedFor(@TempDir final Path dir) throws IOException {
        final long bytes = ThreadLocalRandom.current().nextLong(1, 1_000_000);
        for (int turn = 1; turn <= 3; ++turn) {
            Files.write(
                dir.resolve(String.format("plaïn-%d.window.csv", turn)),
                String.format("start,stop,bytes\n5,9,%d\n", bytes * turn).getBytes(StandardCharsets.UTF_8)
            );
        }
        MatcherAssert.assertThat(
            "does not leave out the run that the build did not ask for",
            StreamSupport.stream(new Series(dir, "plaïn", 2).spliterator(), false).mapToLong(Run::bytes).sum(),
            Matchers.equalTo(3 * bytes)
        );
    }
}
