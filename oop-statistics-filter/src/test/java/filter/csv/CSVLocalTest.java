package filter.csv;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class CSVLocalTest {

    @Test
    void readsFileRelativeToDirectory(@TempDir final Path dir) throws IOException {
        final String line = String.format("\"%s\",\"%d\"", UUID.randomUUID(), System.nanoTime());
        Files.createDirectories(dir.resolve("ферма"));
        Files.write(dir.resolve("ферма/list.csv"), line.getBytes(StandardCharsets.UTF_8));
        MatcherAssert.assertThat(
            "does not read the CSV relative to its directory",
            new BufferedReader(new CSVLocal(dir, "ферма/list.csv").reader()).readLine(),
            Matchers.equalTo(line)
        );
    }
}
