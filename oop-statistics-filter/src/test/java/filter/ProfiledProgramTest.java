package filter;

import filter.app.AppGitHub;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class ProfiledProgramTest {

    @Test
    void listsTitlesOfItsLibraries() {
        MatcherAssert.assertThat(
            "does not list the titles of the libraries analyzed in the program",
            new ProfiledProgram(
                "teal-ľynx",
                "Ẃritten by hand",
                new Framework(
                    "Fŏo 4.0.17",
                    "teal",
                    new Release(new AppGitHub("https://example.com/foo.git", "v4.0.17"), Collections.emptyList()),
                    "org.fŏo"
                ),
                new Framework(
                    "Bär 0.3.2",
                    "teal",
                    new Release(new AppGitHub("https://example.com/bar.git", "0.3.2"), Collections.emptyList()),
                    "org.bär"
                )
            ).libraries(),
            Matchers.contains("Fŏo 4.0.17", "Bär 0.3.2")
        );
    }

    @Test
    void listsRunsOfEveryMode(@TempDir final Path dir) {
        final int repeats = new Random().nextInt(9) + 1;
        MatcherAssert.assertThat(
            "does not list the runs of the program in each of its four modes",
            new ProfiledProgram(
                "plum-ŏtter",
                "Ẃritten by hand",
                new Framework(
                    "Fŏo 1.2.3",
                    "plum",
                    new Release(new AppGitHub("https://example.com/foo.git", "v1.2.3"), Collections.emptyList()),
                    "org.fŏo"
                )
            ).runs(dir, repeats),
            Matchers.hasSize(4 * repeats)
        );
    }

    @Test
    void readsLastTracedRunFromDirectoryOfProgram(@TempDir final Path dir) throws IOException {
        final int traces = new Random().nextInt(9) + 1;
        final long bytes = new Random().nextInt(Integer.MAX_VALUE) + 1L;
        Files.createDirectories(dir.resolve("plum"));
        Files.write(
            dir.resolve("plum").resolve(String.format("traced-%d.window.csv", traces)),
            String.format("start,stop,bytes\n5,9,%d\n", bytes).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not read the last traced run from the directory of the program",
            new ProfiledProgram(
                "plum-ŏtter",
                "Ẃritten by hand",
                new Framework(
                    "Fŏo 1.2.3",
                    "plum",
                    new Release(new AppGitHub("https://example.com/foo.git", "v1.2.3"), Collections.emptyList()),
                    "org.fŏo"
                )
            ).runs(dir, traces).get(4 * traces - 1).bytes(),
            Matchers.equalTo(bytes)
        );
    }
}
