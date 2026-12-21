package agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class WatchTest {

    @Test
    void writesAllocatedBytesOfWindow(@TempDir final Path dir) throws IOException, InterruptedException {
        final Path prefix = dir.resolve("run");
        final Thread thread = new Thread(new Watch(prefix, new Sites(), new Entries()));
        thread.setDaemon(true);
        thread.start();
        Files.createFile(dir.resolve("run.start"));
        Thread.sleep(300L);
        Files.createFile(dir.resolve("run.stop"));
        Assertions.assertTimeoutPreemptively(Duration.ofSeconds(10L), () -> thread.join());
        MatcherAssert.assertThat(
            "does not write the start, the stop, and the allocated bytes of the window",
            Files.readAllLines(dir.resolve("run.window.csv")).get(1),
            Matchers.matchesPattern("[0-9]{13},[0-9]{13},[1-9][0-9]*")
        );
    }

    @Test
    void writesHeaderOfSites(@TempDir final Path dir) throws IOException {
        final Path prefix = dir.resolve("empty");
        final Thread thread = new Thread(new Watch(prefix, new Sites(), new Entries()));
        thread.setDaemon(true);
        thread.start();
        Files.createFile(dir.resolve("empty.start"));
        Files.createFile(dir.resolve("empty.stop"));
        Assertions.assertTimeoutPreemptively(Duration.ofSeconds(10L), () -> thread.join());
        MatcherAssert.assertThat(
            "does not write the header of the sites",
            Files.readAllLines(dir.resolve("empty.sites.csv")),
            Matchers.contains("site,kind,caller,method,owner,name,descriptor,receiver,target,instances,reuses,calls")
        );
    }

    @Test
    void writesHeaderOfMethods(@TempDir final Path dir) throws IOException {
        final Path prefix = dir.resolve("quiet");
        final Thread thread = new Thread(new Watch(prefix, new Sites(), new Entries()));
        thread.setDaemon(true);
        thread.start();
        Files.createFile(dir.resolve("quiet.start"));
        Files.createFile(dir.resolve("quiet.stop"));
        Assertions.assertTimeoutPreemptively(Duration.ofSeconds(10L), () -> thread.join());
        MatcherAssert.assertThat(
            "does not write the header of the methods",
            Files.readAllLines(dir.resolve("quiet.methods.csv")),
            Matchers.contains("class,method,descriptor,calls")
        );
    }
}
