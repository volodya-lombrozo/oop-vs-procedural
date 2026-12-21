package profiling;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

final class WindowTest {

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsWindowThatLastedAtMostSecondLongerThanAsked(@TempDir final Path dir) throws Exception {
        final int window = 2 + new Random().nextInt(50);
        WindowTest.written(dir, window * 1000L + 1L + new Random().nextInt(1000));
        MatcherAssert.assertThat(
            "The window was refused, though it lasted at most a second longer than asked",
            WindowTest.status(WindowTest.builder(dir, "/opt/программа один/start.sh", window)),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsWindowThatLastedAtMostSecondShorterThanAsked(@TempDir final Path dir) throws Exception {
        final int window = 2 + new Random().nextInt(50);
        WindowTest.written(dir, window * 1000L - 1000L + new Random().nextInt(1000));
        MatcherAssert.assertThat(
            "The window was refused, though it lasted at most a second shorter than asked",
            WindowTest.status(WindowTest.builder(dir, "/srv/half, v2.jar", window)),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsWindowThatLastedLongerThanAsked(@TempDir final Path dir) throws Exception {
        final int window = 2 + new Random().nextInt(50);
        WindowTest.written(dir, window * 1000L + 1001L + new Random().nextInt(999));
        MatcherAssert.assertThat(
            "The window was not refused, though it lasted longer than asked",
            WindowTest.status(WindowTest.builder(dir, "/home/ö/vertx/start.sh", window)),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsWindowThatLastedShorterThanAsked(@TempDir final Path dir) throws Exception {
        final int window = 2 + new Random().nextInt(50);
        WindowTest.written(dir, window * 1000L - 1001L - new Random().nextInt(999));
        MatcherAssert.assertThat(
            "The window was not refused, though it lasted shorter than asked",
            WindowTest.status(WindowTest.builder(dir, "/tmp/kafka 3/start.sh", window)),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void namesProgramWhoseWindowLastedLongerThanAsked(@TempDir final Path dir) throws Exception {
        final int window = 2 + new Random().nextInt(50);
        final long span = window * 1000L + 1001L + new Random().nextInt(100_000);
        WindowTest.written(dir, span);
        WindowTest.status(WindowTest.builder(dir, "/var/struts — 2/start.sh", window));
        MatcherAssert.assertThat(
            "The refusal did not name the program and the length of its window",
            new String(Files.readAllBytes(dir.resolve("window.log")), StandardCharsets.UTF_8).trim(),
            Matchers.equalTo(
                String.format(
                    Locale.ROOT,
                    "The window of /var/struts — 2/start.sh lasted %d.%03d seconds instead of %d",
                    span / 1000L, span % 1000L, window
                )
            )
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsWindowThatAgentWritesLater(@TempDir final Path dir) throws Exception {
        final int window = 2 + new Random().nextInt(50);
        final Process process = WindowTest.builder(dir, "/opt/tomcat/start.sh", window).start();
        Thread.sleep(1500L + new Random().nextInt(1500));
        WindowTest.written(dir, window * 1000L + new Random().nextInt(500));
        if (!process.waitFor(90L, TimeUnit.SECONDS)) {
            process.destroy();
            throw new IllegalStateException("The script window.sh did not stop in 90 seconds");
        }
        MatcherAssert.assertThat(
            "The window was refused, though the agent wrote it a few seconds after the call",
            process.exitValue(),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsCallWithoutLengthOfWindow(@TempDir final Path dir) throws Exception {
        WindowTest.written(dir, new Random().nextInt(1000));
        final ProcessBuilder builder = WindowTest.builder(dir, "/opt/dropwizard/start.sh", 0);
        builder.environment().remove("WINDOW");
        MatcherAssert.assertThat(
            "The window was not refused, though nobody said how long it had to last",
            WindowTest.status(builder),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void explainsProgramThatStoppedBeforeAgentWroteWindow(@TempDir final Path dir) throws Exception {
        WindowTest.status(
            WindowTest.builder(dir, "/opt/derby — 10/start.sh", 2 + new Random().nextInt(50), WindowTest.stopped())
        );
        MatcherAssert.assertThat(
            "The refusal did not say that the program stopped before its agent wrote the window",
            new String(Files.readAllBytes(dir.resolve("window.log")), StandardCharsets.UTF_8).trim(),
            Matchers.equalTo(
                String.format(
                    "The program of /opt/derby — 10/start.sh stopped before its agent wrote %s, see %s",
                    dir.resolve("traced.window.csv"), dir.resolve("traced.log")
                )
            )
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsWindowThatAgentWroteBeforeProgramStopped(@TempDir final Path dir) throws Exception {
        final int window = 2 + new Random().nextInt(50);
        WindowTest.written(dir, window * 1000L + new Random().nextInt(500));
        MatcherAssert.assertThat(
            "The window was refused, though the agent wrote it before the program stopped",
            WindowTest.status(WindowTest.builder(dir, "/srv/micronaut/start.sh", window, WindowTest.stopped())),
            Matchers.equalTo(0)
        );
    }

    private static long stopped() throws Exception {
        final Process process = new ProcessBuilder("true").start();
        if (!process.waitFor(30L, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IllegalStateException("The command true did not stop in 30 seconds");
        }
        return process.pid();
    }

    private static void written(final Path dir, final long span) throws IOException {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final Path temp = dir.resolve("traced.window.csv.tmp");
        Files.write(
            temp,
            String.format(
                "start,stop,bytes\n%d,%d,%d\n", opened, opened + span, new Random().nextInt(1_000_000)
            ).getBytes(StandardCharsets.UTF_8)
        );
        Files.move(temp, dir.resolve("traced.window.csv"), StandardCopyOption.ATOMIC_MOVE);
    }

    private static ProcessBuilder builder(final Path dir, final String name, final int window) {
        return WindowTest.builder(dir, name, window, ProcessHandle.current().pid());
    }

    private static ProcessBuilder builder(final Path dir, final String name, final int window, final long pid) {
        final ProcessBuilder builder = new ProcessBuilder(
            Paths.get("src/main/profiling/window.sh").toAbsolutePath().toString(),
            dir.resolve("traced").toString(),
            name,
            Long.toString(pid)
        ).redirectErrorStream(true).redirectOutput(dir.resolve("window.log").toFile());
        builder.environment().put("WINDOW", Integer.toString(window));
        return builder;
    }

    private static int status(final ProcessBuilder builder) throws Exception {
        final Process process = builder.start();
        if (!process.waitFor(90L, TimeUnit.SECONDS)) {
            process.destroy();
            throw new IllegalStateException("The script window.sh did not stop in 90 seconds");
        }
        return process.exitValue();
    }
}
