package filter.statistics;

import filter.app.FakeApp;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class CaseTest {

    @Test
    void writesSourceOfAllocatedClass(@TempDir final Path dir) throws IOException {
        final String name = String.format("Знак%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = String.join(
            "\n",
            "package cs;",
            String.format("final class %s {", name),
            "    int show() {",
            "        return 3;",
            "    }",
            "}",
            "public final class Use {",
            "    int run() {",
            String.format("        return new %s().show();", name),
            "    }",
            "}"
        );
        MatcherAssert.assertThat(
            "does not write the source of the class whose object the case allocates",
            new JSONObject(
                new ProbedSites(
                    "Use 2.1",
                    Collections.singletonList(
                        new ProbedRun(dir, String.format("4,new,cs.Use,run()I,cs.%s,,,,,2", name)).run()
                    ),
                    new Code(
                        Collections.singletonList(new CompiledJar(dir, "cs/Use", source).path()),
                        new FakeApp(new SourceTree(dir, "cs/Use.java", source).path())
                    ),
                    "cs"
                ).iterator().next().context().get().json("case-0001", "use")
            ).getString("source"),
            Matchers.equalTo(
                String.join(
                    "\n",
                    String.format("final class %s {", name),
                    "    int show() {",
                    "        return 3;",
                    "    }",
                    "}"
                )
            )
        );
    }
}
