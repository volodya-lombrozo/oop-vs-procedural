package filter.statistics;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class StatisticsCaseDisposableTest {

    @Test
    void countsDeclaredDisposableSites(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 50);
        MatcherAssert.assertThat(
            "does not count the declared allocation sites whose object serves one call",
            new StatisticsCaseDisposable(
                "Ось 1.0",
                new ProbedRun(dir).run(),
                IntStream.range(0, count).boxed().collect(
                    Collectors.toMap(
                        index -> String.format("ре.Ось,m%d()V", index),
                        index -> new ProbedBody(
                            Arrays.asList("new,ре.Fmt,,", "new,ре.Pad,,"),
                            new HashMap<>(
                                Collections.singletonMap(0, Disposal.DISPOSABLE)
                            )
                        )
                    )
                ),
                Collections.emptySet(),
                "ре"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Declared Disposable=%d", count))
        );
    }

    @Test
    void countsExecutedAllocationsOfDisposableSites(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not count the executed allocations of the sites whose object serves one call",
            new StatisticsCaseDisposable(
                "Mill 3.1",
                new ProbedRun(
                    dir,
                    String.format(Locale.ROOT, "17,new,fb.Mill,grind(I)I,fb.Fmt,,,,,%d", count),
                    String.format(
                        Locale.ROOT, "18,special,fb.Mill,grind(I)I,fb.Fmt,<init>,()V,,,%d", count
                    )
                ).run(),
                Collections.singletonMap(
                    "fb.Mill,grind(I)I",
                    new ProbedBody(
                        Arrays.asList("new,fb.Fmt,,", "special,fb.Fmt,<init>,()V"),
                        Collections.singletonMap(0, Disposal.DISPOSABLE)
                    )
                ),
                Collections.emptySet(),
                "fb"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Executed Disposable=%d", count))
        );
    }

    @Test
    void sharesDisposableAllocationsAmongAllAllocationsOfLibrary(@TempDir final Path dir) throws IOException {
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        labels.put(0, Disposal.DISPOSABLE);
        labels.put(1, Disposal.KEPT);
        MatcherAssert.assertThat(
            "does not share the disposable allocations among all allocations of the library, the unmatched ones included",
            new StatisticsCaseDisposable(
                "Kiln 0.3",
                new ProbedRun(
                    dir,
                    "4,new,fc.Kiln,fire()V,fc.Coal,,,,,1",
                    "5,new,fc.Kiln,fire()V,fc.Ash,,,,,2",
                    "9,new,fc.Kiln$$Proxy,fire()V,fc.Ash,,,,,5",
                    "11,new,zz.Other,fire()V,zz.Ash,,,,,40",
                    "12,static,fc.Kiln,fire()V,fc.Kiln,heat,()V,,,100"
                ).run(),
                Collections.singletonMap(
                    "fc.Kiln,fire()V",
                    new ProbedBody(Arrays.asList("new,fc.Coal,,", "new,fc.Ash,,", "static,fc.Kiln,heat,()V"), labels)
                ),
                Collections.emptySet(),
                "fc"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Executed Disposable, %=12.5000")
        );
    }

    @Test
    void countsAllocationsOfUnmatchedSitesApart(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not count the allocations of the sites that no JAR of the library compiles apart",
            new StatisticsCaseDisposable(
                "Loom 7.7",
                new ProbedRun(
                    dir, String.format(Locale.ROOT, "3,new,fd.Loom$$Generated,weave()V,fd.Yarn,,,,,%d", count)
                ).run(),
                Collections.emptyMap(),
                Collections.emptySet(),
                "fd"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Executed Unmatched=%d", count))
        );
    }

    @Test
    void countsUnmatchedSites(@TempDir final Path dir) throws IOException {
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        labels.put(0, Disposal.DISPOSABLE);
        labels.put(1, Disposal.KEPT);
        MatcherAssert.assertThat(
            "does not count the rows of allocation sites that stay unmatched",
            new StatisticsCaseDisposable(
                "Vat 2.2",
                new ProbedRun(
                    dir,
                    "21,new,fe.Vat,brew()V,fe.Hop,,,,,3",
                    "70,new,fe.Vat$$Lambda,run()V,fe.Hop,,,,,6",
                    "71,new,fe.Vat,stir()V,fe.Malt,,,,,9"
                ).run(),
                Collections.singletonMap(
                    "fe.Vat,brew()V",
                    new ProbedBody(Arrays.asList("new,fe.Hop,,", "new,fe.Hop,,"), labels)
                ),
                Collections.emptySet(),
                "fe"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Unmatched Sites=3")
        );
    }

    @Test
    void countsDeclaredUnresolvedSites(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 50);
        MatcherAssert.assertThat(
            "does not count the declared allocation sites whose constructor or call the analysis cannot follow",
            new StatisticsCaseDisposable(
                "Брод 4.2",
                new ProbedRun(dir).run(),
                IntStream.range(0, count).boxed().collect(
                    Collectors.toMap(
                        index -> String.format("бр.Брод,w%d()V", index),
                        index -> new ProbedBody(
                            Arrays.asList("new,бр.Ford,,", "new,бр.Raft,,"),
                            Collections.singletonMap(1, Disposal.UNRESOLVED)
                        )
                    )
                ),
                Collections.emptySet(),
                "бр"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Declared Unresolved=%d", count))
        );
    }

    @Test
    void countsExecutedAllocationsOfUnresolvedSites(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not count the executed allocations of the sites whose constructor or call the analysis cannot follow",
            new StatisticsCaseDisposable(
                "Quay 5.9",
                new ProbedRun(
                    dir,
                    String.format(Locale.ROOT, "40,new,fg.Quay,dock(J)V,fg.Rope,,,,,%d", count),
                    String.format(Locale.ROOT, "41,special,fg.Quay,dock(J)V,fg.Rope,<init>,()V,,,%d", count)
                ).run(),
                Collections.singletonMap(
                    "fg.Quay,dock(J)V",
                    new ProbedBody(
                        Arrays.asList("new,fg.Rope,,", "special,fg.Rope,<init>,()V"),
                        Collections.singletonMap(0, Disposal.UNRESOLVED)
                    )
                ),
                Collections.emptySet(),
                "fg"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Executed Unresolved=%d", count))
        );
    }

    @Test
    void countsDeclaredDisposableSitesThatAllocateClassesOfLibrary(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 50);
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        labels.put(0, Disposal.DISPOSABLE);
        labels.put(1, Disposal.DISPOSABLE);
        MatcherAssert.assertThat(
            "does not count apart the declared disposable sites whose allocated class belongs to the library",
            new StatisticsCaseDisposable(
                "Жёлоб 2.4",
                new ProbedRun(dir).run(),
                IntStream.range(0, count).boxed().collect(
                    Collectors.toMap(
                        index -> String.format("жё.Жёлоб,q%d()V", index),
                        index -> new ProbedBody(Arrays.asList("new,жё.Gutter$Pipe,,", "new,java.util.HashSet,,"), labels)
                    )
                ),
                Collections.emptySet(),
                "жё"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Declared Own Disposable=%d", count))
        );
    }

    @Test
    void countsExecutedAllocationsOfDisposableSitesThatAllocateClassesOfLibrary(@TempDir final Path dir)
        throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        labels.put(0, Disposal.DISPOSABLE);
        labels.put(2, Disposal.DISPOSABLE);
        MatcherAssert.assertThat(
            "does not count apart the executed allocations of disposable sites whose allocated class belongs to the library",
            new StatisticsCaseDisposable(
                "Sluice 8.3",
                new ProbedRun(
                    dir,
                    String.format(Locale.ROOT, "61,new,fh.Sluice,open()V,fh.Gate,,,,,%d", count),
                    "62,special,fh.Sluice,open()V,fh.Gate,<init>,()V,,,7",
                    "63,new,fh.Sluice,open()V,java.io.File,,,,,7"
                ).run(),
                Collections.singletonMap(
                    "fh.Sluice,open()V",
                    new ProbedBody(
                        Arrays.asList("new,fh.Gate,,", "special,fh.Gate,<init>,()V", "new,java.io.File,,"),
                        labels
                    )
                ),
                Collections.emptySet(),
                "fh"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Executed Own Disposable=%d", count))
        );
    }

    @Test
    void sharesOwnDisposableAllocationsAmongAllAllocationsOfLibrary(@TempDir final Path dir) throws IOException {
        final Map<Integer, Disposal> labels = new HashMap<>(0);
        labels.put(0, Disposal.DISPOSABLE);
        labels.put(1, Disposal.DISPOSABLE);
        MatcherAssert.assertThat(
            "does not share the own disposable allocations among all allocations of the library",
            new StatisticsCaseDisposable(
                "Weir 1.6",
                new ProbedRun(
                    dir,
                    "30,new,fi.Weir,hold()V,fi.Dam,,,,,3",
                    "31,new,fi.Weir,hold()V,io.netty.Buf,,,,,9",
                    "32,new,fi.Weir$$Proxy,hold()V,fi.Dam,,,,,12"
                ).run(),
                Collections.singletonMap(
                    "fi.Weir,hold()V",
                    new ProbedBody(Arrays.asList("new,fi.Dam,,", "new,io.netty.Buf,,"), labels)
                ),
                Collections.emptySet(),
                "fi"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Executed Own Disposable, %=12.5000")
        );
    }

    @Test
    void countsDeclaredSitesOfUnsourcedClassesApart(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 50);
        final Map<String, ProbedBody> sites = new HashMap<>(0);
        sites.put(
            "pa.Пул,get()V",
            new ProbedBody(Arrays.asList("new,pa.Fmt,,", "new,pa.Pad,,"), Collections.singletonMap(0, Disposal.KEPT))
        );
        sites.put(
            "pa.HikariProxyПул,close()V",
            new ProbedBody(
                IntStream.range(0, count).mapToObj(index -> "new,pa.Fmt,,").collect(Collectors.toList()),
                IntStream.range(0, count).boxed().collect(Collectors.toMap(index -> index, index -> Disposal.DISPOSABLE))
            )
        );
        MatcherAssert.assertThat(
            "does not count the declared allocation sites of the classes that no production source declares apart",
            new StatisticsCaseDisposable(
                "Пул 5.0",
                new ProbedRun(dir).run(),
                sites,
                Collections.singleton("pa.HikariProxyПул"),
                "pa"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Declared Unsourced=%d", count))
        );
    }

    @Test
    void countsExecutedAllocationsOfUnsourcedClassesApart(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not count the executed allocations of the classes that no production source declares apart",
            new StatisticsCaseDisposable(
                "Кафка 3.4",
                new ProbedRun(
                    dir,
                    String.format(Locale.ROOT, "6,new,pb.message.Запрос,read()V,pb.Buf,,,,,%d", count),
                    "7,new,pb.Брокер,serve()V,pb.Buf,,,,,13"
                ).run(),
                Collections.emptyMap(),
                Collections.singleton("pb.message.Запрос"),
                "pb"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Executed Unsourced=%d", count))
        );
    }

    @Test
    void keepsAllocationsOfUnsourcedClassesInTotal(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not keep the allocations of the classes that no production source declares among all allocations",
            new StatisticsCaseDisposable(
                "Netty 4.1",
                new ProbedRun(
                    dir,
                    String.format(Locale.ROOT, "2,new,pc.ObjectHashMap,put()V,pc.Entry,,,,,%d", count),
                    "3,new,pc.Канал,read()V,pc.Buf,,,,,9"
                ).run(),
                Collections.emptyMap(),
                Collections.singleton("pc.ObjectHashMap"),
                "pc"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Total=%d", count + 9))
        );
    }

    @Test
    void sharesUnsourcedAllocationsAmongAllAllocationsOfLibrary(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not share the allocations of the classes that no production source declares among all allocations",
            new StatisticsCaseDisposable(
                "Прокси 0.2",
                new ProbedRun(
                    dir,
                    "40,new,pd.Proxy,wrap()V,pd.Conn,,,,,3",
                    "41,new,pd.Pool,take()V,pd.Conn,,,,,5"
                ).run(),
                Collections.emptyMap(),
                Collections.singleton("pd.Proxy"),
                "pd"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Executed Unsourced, %=37.5000")
        );
    }
}
