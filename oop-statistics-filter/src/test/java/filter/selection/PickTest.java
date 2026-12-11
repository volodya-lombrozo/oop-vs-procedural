package filter.selection;

import filter.app.FakeApp;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class PickTest {

    @Test
    void measuresItselfBySnapshot(@TempDir final Path dir) throws IOException {
        final long stars = new Random().nextInt(90_000);
        final long forks = new Random().nextInt(40_000);
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/ŝ")).resolve("Ŵ.java"),
            "class Ŵ {\n}\n".getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not take its stars, forks, and days from its row of the snapshot",
            new Pick("Ŧomcat", "ŵ/ŧomcat", "ŧomcat.org", new FakeApp(dir)).cells(
                new Listing("- [Ŧomcat](https://ŧomcat.org) - Ŝerver.\n"),
                new Snapshot(
                    () -> new StringReader(
                        String.format(
                            "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,7,3,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\nŵ/ŧomcat,%d,%d,2011-10-01,2026-11-30,ƈ0ffee,2023-02-26\n",
                            stars,
                            forks
                        )
                    )
                )
            ),
            Matchers.contains(
                "Ŧomcat",
                String.valueOf(stars),
                String.valueOf(forks),
                "2",
                "2011-10-01",
                "true",
                "2026-11-30",
                "2023-02-26"
            )
        );
    }

    @Test
    void findsItselfInListByRepository(@TempDir final Path dir) {
        MatcherAssert.assertThat(
            "does not find itself in a list that links to its repository and not to its site",
            new Pick("Ŝtruts", "ŵ/ŝtruts", "ŝtruts.org", new FakeApp(dir)).cells(
                new Listing("- [Ŝtruts](https://github.com/ŵ/ŝtruts) - Ŵeb.\n"),
                new Snapshot(
                    () -> new StringReader(
                        "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ŝtruts,7,3,2014-01-15,2026-11-30,ƈ0ffee,2023-02-26\n"
                    )
                )
            ),
            Matchers.hasItem("true")
        );
    }

    @Test
    void asksApiForFreshCells(@TempDir final Path dir) throws IOException {
        final long stars = new Random().nextInt(90_000);
        final long forks = new Random().nextInt(40_000);
        try (FakeGitHub fake = new FakeGitHub(
            "/repos/ŵ/ķafka",
            String.format(
                "{\"stargazers_count\":%d,\"forks_count\":%d,\"created_at\":\"2011-08-15T19:39:13Z\"}",
                stars,
                forks
            )
        )) {
            fake.start();
            MatcherAssert.assertThat(
                "does not ask the API for the stars, the forks, and the creation day of its repository",
                new Pick("Ķafka", "ŵ/ķafka", "ķafka.org", new FakeApp(dir)).answer(new GitHub(fake.base(), "")),
                Matchers.contains("ŵ/ķafka", String.valueOf(stars), String.valueOf(forks), "2011-08-15")
            );
        }
    }
}
