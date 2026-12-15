package filter;

import filter.app.AppGitHub;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class FrameworkTest {

    @Test
    void leavesClassThatOnlyStartsWithNameOfItsClass() {
        MatcherAssert.assertThat(
            "covers a method of a class whose name only starts with the name of a class of the library",
            new Framework(
                "Bąr 4.5.6",
                "fig",
                new Release(new AppGitHub("https://example.com/bar.git", "v4.5.6"), Collections.emptyList()),
                "org.bąr.dialect",
                "org.bąr.Çache"
            ).covers("org.bąr.ÇacheMode.values()V"),
            Matchers.is(false)
        );
    }

    @Test
    void leavesProxyThatJdkPutsIntoItsPackage() {
        MatcherAssert.assertThat(
            "covers a method of a proxy that the JDK put into a package of the library",
            new Framework(
                "Bąr 4.5.6",
                "fig",
                new Release(new AppGitHub("https://example.com/bar.git", "v4.5.6"), Collections.emptyList()),
                "org.bąr"
            ).covers(
                String.format("org.bąr.core.$Proxy%d.hashCode()I", ThreadLocalRandom.current().nextInt(0, 9999))
            ),
            Matchers.is(false)
        );
    }

    @Test
    void readsDispatchOfEveryProbedRunThatBuildAskedFor(@TempDir final Path dir) throws IOException {
        final long calls = ThreadLocalRandom.current().nextLong(1, 100_000);
        Files.createDirectories(dir.resolve("plum"));
        for (int turn = 1; turn <= 3; ++turn) {
            Files.write(
                dir.resolve("plum").resolve(String.format("probed-%d.sites.csv", turn)),
                String.format(
                    "site,kind,caller,method,owner,name,descriptor,receiver,target,calls\n0,static,org.fŏo.Ä,m()V,a.C,f,()V,,,%d\n",
                    calls * turn
                ).getBytes(StandardCharsets.UTF_8)
            );
            Files.write(
                dir.resolve("plum").resolve(String.format("probed-%d.window.csv", turn)),
                "start,stop,bytes\n1000,2000,7\n".getBytes(StandardCharsets.UTF_8)
            );
            Files.write(
                dir.resolve("plum").resolve(String.format("probed-%d.jtl", turn)),
                "timeStamp,success\n1500,true\n".getBytes(StandardCharsets.UTF_8)
            );
        }
        MatcherAssert.assertThat(
            "does not read the dispatch of each probed run that the build asked for, and of no other",
            new Framework(
                "Fŏo 1.2.3",
                "plum",
                new Release(new AppGitHub("https://example.com/foo.git", "v1.2.3"), Collections.emptyList()),
                "org.fŏo"
            ).dispatch(dir, 2)
                .flatMap(row -> row.cells().stream())
                .filter(cell -> "Calls".equals(cell.header()))
                .mapToLong(cell -> Long.parseLong(String.valueOf(cell.value())))
                .sum(),
            Matchers.equalTo(3 * calls)
        );
    }
}
