package filter.statistics;

import filter.claim.Names;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.apache.commons.csv.CSVRecord;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class ProbedBodyTest {

    @Test
    void labelsRowWhoseSitesOfOneClassAgree() {
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        labels.put(0, Disposal.DISPOSABLE);
        labels.put(2, Disposal.DISPOSABLE);
        final List<CSVRecord> rows = new ProbedRows(
            String.format("%d,new,жа.Use,run()V,жа.Fmt,,,,,3", ThreadLocalRandom.current().nextInt(1, 100_000))
        ).all();
        MatcherAssert.assertThat(
            "does not label a row whose class the body allocates at sites with one label",
            new ProbedBody(
                Arrays.asList("new,жа.Fmt,,", "special,жа.Fmt,<init>,()V", "new,жа.Fmt,,", "special,жа.Fmt,<init>,()V"),
                labels
            ).label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.DISPOSABLE))
        );
    }

    @Test
    void findsSiteOfRowThroughBaseOfAnotherRow() {
        final int base = ThreadLocalRandom.current().nextInt(1, 100_000);
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        labels.put(0, Disposal.DISPOSABLE);
        labels.put(3, Disposal.KEPT);
        final List<CSVRecord> rows = new ProbedRows(
            String.format("%d,new,ka.Use,run()V,ka.Fmt,,,,,5", base),
            String.format("%d,virtual,ka.Use,run()V,ka.Fmt,show,()V,ka.Fmt,ka.Fmt,5", base + 2)
        ).all();
        MatcherAssert.assertThat(
            "does not find the site of a row through the base that another row of the body tells",
            new ProbedBody(
                Arrays.asList(
                    "new,ka.Fmt,,", "special,ka.Fmt,<init>,()V", "virtual,ka.Fmt,show,()V",
                    "new,ka.Fmt,,", "special,ka.Fmt,<init>,()V"
                ),
                labels
            ).label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.DISPOSABLE))
        );
    }

    @Test
    void leavesRowUnmatchedWhenNoOtherRowTellsBase() {
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        labels.put(0, Disposal.DISPOSABLE);
        labels.put(2, Disposal.KEPT);
        final List<CSVRecord> rows = new ProbedRows(
            String.format("%d,new,ла.Use,run()V,ла.Fmt,,,,,8", ThreadLocalRandom.current().nextInt(1, 100_000))
        ).all();
        MatcherAssert.assertThat(
            "does not leave a row unmatched when its class has sites with several labels and no base is known",
            new ProbedBody(
                Arrays.asList("new,ла.Fmt,,", "special,ла.Fmt,<init>,()V", "new,ла.Fmt,,", "special,ла.Fmt,<init>,()V"),
                labels
            ).label(rows.get(0), rows),
            Matchers.is(Optional.empty())
        );
    }

    @Test
    void findsSiteOfRowUnderSecondClassLoader() {
        final int base = ThreadLocalRandom.current().nextInt(1, 100_000);
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        labels.put(0, Disposal.KEPT);
        labels.put(3, Disposal.CHAINED);
        final List<CSVRecord> rows = new ProbedRows(
            String.format("%d,new,ма.Use,run()V,ма.Kit,,,,,5", base),
            String.format("%d,virtual,ма.Use,run()V,ма.Kit,a,()Lма/Kit;,ма.Kit,ма.Kit,5", base + 2),
            String.format("%d,virtual,ма.Use,run()V,ма.Kit,a,()Lма/Kit;,ма.Kit,ма.Kit,9", base + 900),
            String.format("%d,new,ма.Use,run()V,ма.Kit,,,,,9", base + 901)
        ).all();
        MatcherAssert.assertThat(
            "does not find the site of a row through the base of its own class loader",
            new ProbedBody(
                Arrays.asList(
                    "new,ма.Kit,,", "special,ма.Kit,<init>,()V", "virtual,ма.Kit,a,()Lма/Kit;",
                    "new,ма.Kit,,", "special,ма.Kit,<init>,()V"
                ),
                labels
            ).label(rows.get(3), rows),
            Matchers.is(Optional.of(Disposal.CHAINED))
        );
    }

    @Test
    void leavesRowUnmatchedWhenAnotherRowOfItsWindowDoesNotFit() {
        final int base = ThreadLocalRandom.current().nextInt(1, 100_000);
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        labels.put(0, Disposal.DISPOSABLE);
        labels.put(3, Disposal.KEPT);
        final List<CSVRecord> rows = new ProbedRows(
            String.format("%d,new,на.Use,run()V,на.Fmt,,,,,5", base + 3),
            String.format("%d,virtual,на.Use,run()V,на.Fmt,show,()V,на.Fmt,на.Fmt,5", base + 2),
            String.format("%d,virtual,на.Use,run()V,на.Fmt,show,()V,на.Fmt,на.Fmt,5", base + 1)
        ).all();
        MatcherAssert.assertThat(
            "does not leave a row unmatched when another row inside the window of its base does not fit",
            new ProbedBody(
                Arrays.asList(
                    "new,на.Fmt,,", "special,на.Fmt,<init>,()V", "virtual,на.Fmt,show,()V",
                    "new,на.Fmt,,", "special,на.Fmt,<init>,()V"
                ),
                labels
            ).label(rows.get(0), rows),
            Matchers.is(Optional.empty())
        );
    }

    @Test
    void countsOnlySitesThatAllocateClassesOfLibrary() {
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        labels.put(0, Disposal.DISPOSABLE);
        labels.put(2, Disposal.DISPOSABLE);
        labels.put(3, Disposal.DISPOSABLE);
        labels.put(4, Disposal.KEPT);
        MatcherAssert.assertThat(
            "does not count only the disposable sites that allocate a class of the library",
            new ProbedBody(
                Arrays.asList(
                    "new,цв.Petal,,", "special,цв.Petal,<init>,()V", "new,java.util.HashSet,,",
                    "new,цв.Stem$Leaf,,", "new,цв.Root,,"
                ),
                labels
            ).count(Disposal.DISPOSABLE, new Names("цв")),
            Matchers.equalTo(2L)
        );
    }
}
