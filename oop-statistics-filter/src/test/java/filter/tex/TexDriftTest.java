package filter.tex;

import filter.runs.Run;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class TexDriftTest {

    @Test
    void printsLargestDriftAmongRuns(@TempDir final Path dir) throws IOException {
        final int size = (new Random().nextInt(90) + 10) * 10_000;
        Files.write(dir.resolve("plain.window.csv"), "start,stop,bytes\n0,100,1\n".getBytes(StandardCharsets.UTF_8));
        Files.write(
            dir.resolve("plain.jtl"),
            String.format("timeStamp,label,bytes\n1,ĝet,%d\n99,ĝet,%d\n", size, size + size / 10_000 * 137)
                .getBytes(StandardCharsets.UTF_8)
        );
        Files.write(dir.resolve("probed.window.csv"), "start,stop,bytes\n0,100,1\n".getBytes(StandardCharsets.UTF_8));
        Files.write(
            dir.resolve("probed.jtl"),
            String.format("timeStamp,label,bytes\n1,ĝet,%d\n99,ĝet,%d\n", size, size + size / 10_000 * 36)
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not print the largest drift among the runs with two decimals",
            new TexDrift(Arrays.asList(new Run(dir, "probed"), new Run(dir, "plain"))).text(),
            Matchers.equalTo("1.37%\n")
        );
    }

    @Test
    void rejectsNoRuns() {
        final Tex tex = new TexDrift(Collections.emptyList());
        Assertions.assertThrows(
            IllegalStateException.class,
            tex::text,
            "does not reject a drift of no runs"
        );
    }
}
