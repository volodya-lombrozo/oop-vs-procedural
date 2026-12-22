package filter;

import filter.app.FakeApp;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class CasesTest {

    @Test
    void namesEveryProgramInOrder(@TempDir final Path dir) {
        final String first = String.format("лес%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String second = String.format("поле%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        MatcherAssert.assertThat(
            "does not name every program in the order of the programs",
            CasesTest.names(
                new Cases(
                    Arrays.asList(
                        new ProfiledProgram(
                            "a", "b",
                            new Framework("A 1.0", first, new Release(new FakeApp(dir), Collections.emptyList()), "a")
                        ),
                        new ProfiledProgram(
                            "c", "d",
                            new Framework("C 2.0", second, new Release(new FakeApp(dir), Collections.emptyList()), "c")
                        )
                    ),
                    program -> Collections.emptyList(),
                    ThreadLocalRandom.current().nextLong(),
                    ThreadLocalRandom.current().nextInt(2, 500)
                ).json()
            ),
            Matchers.arrayContaining(first, second)
        );
    }

    private static Object[] names(final String json) {
        final JSONArray programs = new JSONObject(json).getJSONArray("programs");
        return IntStream.range(0, programs.length())
            .mapToObj(index -> programs.getJSONObject(index).getString("program"))
            .toArray();
    }
}
