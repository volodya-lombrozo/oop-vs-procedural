package filter;

import filter.app.FakeApp;
import filter.statistics.RanSites;
import filter.statistics.Site;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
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
            this.names(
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

    @Test
    void givesEveryProgramItsShareOfCases(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(2, 5);
        final int share = ThreadLocalRandom.current().nextInt(1, 6);
        final Map<ProfiledProgram, List<Site>> sites = new LinkedHashMap<>(0);
        for (int index = 0; index < count; ++index) {
            sites.put(
                this.program(dir, String.format("прог%d", index)),
                new RanSites(dir, share + ThreadLocalRandom.current().nextInt(0, 6), 0).list()
            );
        }
        MatcherAssert.assertThat(
            "does not give every program the same share of the cases",
            this.counts(
                new Cases(
                    sites.keySet(), sites::get, ThreadLocalRandom.current().nextLong(),
                    share * count + ThreadLocalRandom.current().nextInt(0, count)
                ).json(),
                "cases"
            ),
            Matchers.everyItem(Matchers.is(share))
        );
    }

    @Test
    void countsSkippedSites(@TempDir final Path dir) throws IOException {
        final int bare = ThreadLocalRandom.current().nextInt(1, 7);
        final List<Site> sites = new RanSites(dir, ThreadLocalRandom.current().nextInt(0, 5), bare).list();
        MatcherAssert.assertThat(
            "does not count the drawn sites that it skipped for want of a source",
            this.counts(
                new Cases(
                    Collections.singletonList(this.program(dir, "скип")), program -> sites,
                    ThreadLocalRandom.current().nextLong(), ThreadLocalRandom.current().nextInt(20, 100)
                ).json(),
                "skipped"
            ),
            Matchers.contains(bare)
        );
    }

    @Test
    void countsCasesOfProgramBelowItsShare(@TempDir final Path dir) throws IOException {
        final int sourced = ThreadLocalRandom.current().nextInt(1, 7);
        final List<Site> sites = new RanSites(dir, sourced, ThreadLocalRandom.current().nextInt(0, 5)).list();
        MatcherAssert.assertThat(
            "does not count the cases of a program that has fewer sites than its share",
            this.counts(
                new Cases(
                    Collections.singletonList(this.program(dir, "мало")), program -> sites,
                    ThreadLocalRandom.current().nextLong(), ThreadLocalRandom.current().nextInt(20, 100)
                ).json(),
                "cases"
            ),
            Matchers.contains(sourced)
        );
    }

    @Test
    void numbersCasesAcrossPrograms(@TempDir final Path dir) throws IOException {
        final int first = ThreadLocalRandom.current().nextInt(1, 6);
        final int second = ThreadLocalRandom.current().nextInt(1, 6);
        final Map<ProfiledProgram, List<Site>> sites = new LinkedHashMap<>(0);
        sites.put(this.program(dir, "один"), new RanSites(dir, first, 0).list());
        sites.put(this.program(dir, "два"), new RanSites(dir, second, 0).list());
        final JSONArray cases = new JSONObject(
            new Cases(sites.keySet(), sites::get, ThreadLocalRandom.current().nextLong(), 40).json()
        ).getJSONArray("cases");
        MatcherAssert.assertThat(
            "does not number the cases one after another across all programs",
            IntStream.range(0, cases.length()).mapToObj(index -> cases.getJSONObject(index).getString("id")).toArray(),
            Matchers.equalTo(
                IntStream.rangeClosed(1, first + second).mapToObj(index -> String.format("case-%04d", index)).toArray()
            )
        );
    }

    private ProfiledProgram program(final Path dir, final String name) {
        return new ProfiledProgram(
            "p", "q",
            new Framework(
                String.format("%s 1.0", name), name,
                new Release(new FakeApp(dir), Collections.emptyList()), "dr"
            )
        );
    }

    private List<Integer> counts(final String json, final String key) {
        final JSONArray programs = new JSONObject(json).getJSONArray("programs");
        return IntStream.range(0, programs.length())
            .mapToObj(index -> programs.getJSONObject(index).getInt(key))
            .collect(Collectors.toList());
    }

    private Object[] names(final String json) {
        final JSONArray programs = new JSONObject(json).getJSONArray("programs");
        return IntStream.range(0, programs.length())
            .mapToObj(index -> programs.getJSONObject(index).getString("program"))
            .toArray();
    }
}
