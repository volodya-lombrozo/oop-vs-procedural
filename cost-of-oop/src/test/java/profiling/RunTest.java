package profiling;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

final class RunTest {

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void opensWindowOnlyAfterLoadRecordsItsFirstSample(@TempDir final Path dir) throws Exception {
        final int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        final Path jmeter = RunTest.script(
            dir.resolve("jmeter/bin/jmeter"),
            String.join(
                "\n",
                "#!/usr/bin/env bash",
                "while [ $# -gt 0 ]; do [ \"$1\" = -l ] && jtl=$2; shift; done",
                "echo 'timeStamp,elapsed' > \"${jtl}\"",
                "sleep 4",
                "while true; do echo '1796611367837,7' >> \"${jtl}\"; sleep 0.1; done",
                ""
            )
        );
        final Path start = RunTest.script(
            dir.resolve("start.sh"),
            String.join(
                "\n",
                "#!/usr/bin/env bash",
                "prefix=\"${FLAGS}\"",
                String.format(
                    "python3 -c 'import socket,time; s=socket.socket(); s.bind((\"127.0.0.1\", %d)); s.listen(); time.sleep(600)' &",
                    port
                ),
                "while [ ! -e \"${prefix}.start\" ]; do sleep 0.1; done",
                "cat \"${prefix}.jtl\" > \"${prefix}.seen\" 2> /dev/null || true",
                "while [ ! -e \"${prefix}.stop\" ]; do sleep 0.1; done",
                "echo 'start,stop,bytes' > \"${prefix}.window.csv\"",
                "wait",
                ""
            )
        );
        final Path prefix = dir.resolve("probed");
        final ProcessBuilder builder = new ProcessBuilder(
            Paths.get("src/main/profiling/run.sh").toAbsolutePath().toString(),
            start.toString(),
            dir.resolve("plan.jmx").toString(),
            Integer.toString(port),
            prefix.toString()
        ).redirectErrorStream(true).redirectOutput(dir.resolve("run.log").toFile());
        builder.environment().put("JMETER", jmeter.getParent().getParent().toString());
        builder.environment().put("WARMUP", "1");
        builder.environment().put("WINDOW", "1");
        builder.environment().put("FLAGS", prefix.toString());
        builder.start().waitFor(90L, TimeUnit.SECONDS);
        MatcherAssert.assertThat(
            "The window opened before the load recorded its first sample",
            Files.readAllLines(dir.resolve("probed.seen"), StandardCharsets.UTF_8),
            Matchers.hasSize(Matchers.greaterThan(1))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void opensWindowOnlyAfterLoadFinishesItsFirstPassThroughPlan(@TempDir final Path dir) throws Exception {
        final int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        final Path jmeter = RunTest.script(
            dir.resolve("jmeter/bin/jmeter"),
            String.join(
                "\n",
                "#!/usr/bin/env bash",
                "while [ $# -gt 0 ]; do [ \"$1\" = -l ] && jtl=$2; shift; done",
                "echo 'timeStamp,elapsed,label' > \"${jtl}\"",
                "echo '1796611367837,7,Приём' >> \"${jtl}\"",
                "sleep 4",
                "while true; do",
                "  echo '1796611367837,4012,Поиск владельцев' >> \"${jtl}\"",
                "  sleep 0.1",
                "  echo '1796611367837,7,Приём' >> \"${jtl}\"",
                "  sleep 0.1",
                "done",
                ""
            )
        );
        final Path start = RunTest.script(
            dir.resolve("start.sh"),
            String.join(
                "\n",
                "#!/usr/bin/env bash",
                "prefix=\"${FLAGS}\"",
                String.format(
                    "python3 -c 'import socket,time; s=socket.socket(); s.bind((\"127.0.0.1\", %d)); s.listen(); time.sleep(600)' &",
                    port
                ),
                "while [ ! -e \"${prefix}.start\" ]; do sleep 0.1; done",
                "cat \"${prefix}.jtl\" > \"${prefix}.seen\" 2> /dev/null || true",
                "while [ ! -e \"${prefix}.stop\" ]; do sleep 0.1; done",
                "echo 'start,stop,bytes' > \"${prefix}.window.csv\"",
                "wait",
                ""
            )
        );
        final Path prefix = dir.resolve("probed");
        final ProcessBuilder builder = new ProcessBuilder(
            Paths.get("src/main/profiling/run.sh").toAbsolutePath().toString(),
            start.toString(),
            dir.resolve("plan.jmx").toString(),
            Integer.toString(port),
            prefix.toString()
        ).redirectErrorStream(true).redirectOutput(dir.resolve("run.log").toFile());
        builder.environment().put("JMETER", jmeter.getParent().getParent().toString());
        builder.environment().put("WARMUP", "1");
        builder.environment().put("WINDOW", "1");
        builder.environment().put("FLAGS", prefix.toString());
        builder.start().waitFor(90L, TimeUnit.SECONDS);
        MatcherAssert.assertThat(
            "The window opened before the load came back to the first request of its plan",
            Files.readAllLines(dir.resolve("probed.seen"), StandardCharsets.UTF_8).stream()
                .filter(line -> line.endsWith(",Приём"))
                .count(),
            Matchers.greaterThan(1L)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsWindowThatLastedAtMostSecondLongerThanAsked(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run failed, though its window lasted at most a second longer than asked",
            RunTest.status(dir, 2, 2001L + new Random().nextInt(1000)),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsWindowThatLastedAtMostSecondShorterThanAsked(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run failed, though its window lasted at most a second shorter than asked",
            RunTest.status(dir, 2, 1000L + new Random().nextInt(1000)),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsWindowThatLastedLongerThanAsked(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run did not fail, though its window lasted longer than asked",
            RunTest.status(dir, 2, 3001L + new Random().nextInt(1000)),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsWindowThatLastedShorterThanAsked(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run did not fail, though its window lasted shorter than asked",
            RunTest.status(dir, 2, new Random().nextInt(1000)),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    private static int status(final Path dir, final int window, final long span) throws Exception {
        final int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        final Path jmeter = RunTest.script(
            dir.resolve("jmeter/bin/jmeter"),
            String.join(
                "\n",
                "#!/usr/bin/env bash",
                "while [ $# -gt 0 ]; do [ \"$1\" = -l ] && jtl=$2; shift; done",
                "printf 'timeStamp,elapsed,label\\n1796611367837,7,Приём\\n1796611367837,7,Приём\\n' > \"${jtl}\"",
                "sleep 600",
                ""
            )
        );
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final Path start = RunTest.script(
            dir.resolve("start.sh"),
            String.join(
                "\n",
                "#!/usr/bin/env bash",
                "prefix=\"${FLAGS}\"",
                String.format(
                    "python3 -c 'import socket,time; s=socket.socket(); s.bind((\"127.0.0.1\", %d)); s.listen(); time.sleep(600)' &",
                    port
                ),
                "while [ ! -e \"${prefix}.stop\" ]; do sleep 0.1; done",
                String.format(
                    "printf 'start,stop,bytes\\n%d,%d,%d\\n' > \"${prefix}.window.csv.tmp\"",
                    opened, opened + span, new Random().nextInt(1_000_000)
                ),
                "mv \"${prefix}.window.csv.tmp\" \"${prefix}.window.csv\"",
                "wait",
                ""
            )
        );
        final Path prefix = dir.resolve("probed");
        final ProcessBuilder builder = new ProcessBuilder(
            Paths.get("src/main/profiling/run.sh").toAbsolutePath().toString(),
            start.toString(),
            dir.resolve("plan.jmx").toString(),
            Integer.toString(port),
            prefix.toString()
        ).redirectErrorStream(true).redirectOutput(dir.resolve("run.log").toFile());
        builder.environment().put("JMETER", jmeter.getParent().getParent().toString());
        builder.environment().put("WARMUP", "0");
        builder.environment().put("WINDOW", Integer.toString(window));
        builder.environment().put("FLAGS", prefix.toString());
        final Process process = builder.start();
        if (!process.waitFor(90L, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IllegalStateException("The script run.sh did not stop in 90 seconds");
        }
        return process.exitValue();
    }

    private static Path script(final Path path, final String text) throws IOException {
        Files.createDirectories(path.getParent());
        Files.write(path, text.getBytes(StandardCharsets.UTF_8));
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rwxr-xr-x"));
        return path;
    }
}
