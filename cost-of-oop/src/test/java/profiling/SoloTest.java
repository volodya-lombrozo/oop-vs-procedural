package profiling;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

final class SoloTest {

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsWindowThatLastedAtMostSecondLongerThanAsked(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run failed, though its window lasted at most a second longer than asked",
            SoloTest.status(dir, 2, 2001L + new Random().nextInt(1000)),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsWindowThatLastedAtMostSecondShorterThanAsked(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run failed, though its window lasted at most a second shorter than asked",
            SoloTest.status(dir, 2, 1000L + new Random().nextInt(1000)),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsWindowThatLastedLongerThanAsked(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run did not fail, though its window lasted longer than asked",
            SoloTest.status(dir, 2, 3001L + new Random().nextInt(1000)),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsWindowThatLastedShorterThanAsked(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run did not fail, though its window lasted shorter than asked",
            SoloTest.status(dir, 2, new Random().nextInt(1000)),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void reportsLongWindowOnTerminalThatStopsBackgroundJobsWhenTheyWrite(@TempDir final Path dir) throws Exception {
        final ProcessBuilder builder = SoloTest.builder(
            dir, Paths.get("src/main/profiling/solo.sh").toAbsolutePath().toString(), 2,
            SoloTest.written(3001L + new Random().nextInt(1000))
        );
        builder.command().addAll(0, Arrays.asList("python3", "-c", SoloTest.terminal()));
        SoloTest.status(builder);
        MatcherAssert.assertThat(
            "The run did not report its long window and fail with exit code 1 on a terminal with tostop",
            new String(Files.readAllBytes(dir.resolve("solo.log")), StandardCharsets.UTF_8),
            Matchers.allOf(Matchers.containsString(" seconds instead of 2\r\n"), Matchers.endsWith("exit 1\n"))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsWindowWhenStartedByRelativePath(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run failed, though only the path that started it was relative",
            SoloTest.status(
                SoloTest.builder(
                    dir, "src/main/profiling/solo.sh", 2, SoloTest.written(1500L + new Random().nextInt(1000))
                )
            ),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsWindowWhenStartedByRelativePathThatCdpathAlsoFinds(@TempDir final Path dir) throws Exception {
        final ProcessBuilder builder = SoloTest.builder(
            dir, "src/main/profiling/solo.sh", 2, SoloTest.written(1500L + new Random().nextInt(1000))
        );
        builder.environment().put("CDPATH", ".");
        MatcherAssert.assertThat(
            "The run failed, though only the path that started it was relative and CDPATH held the current folder",
            SoloTest.status(builder),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void leavesNoProcessBehindWhenStoppedWhileWaitingForAgent(@TempDir final Path dir) throws Exception {
        final Process process = SoloTest.builder(
            dir, Paths.get("src/main/profiling/solo.sh").toAbsolutePath().toString(), 2 + new Random().nextInt(2), ""
        ).start();
        final long marked = System.nanoTime() + TimeUnit.SECONDS.toNanos(60L);
        while (!Files.exists(dir.resolve("traced.stop")) && System.nanoTime() < marked) {
            Thread.sleep(100L);
        }
        Thread.sleep(1500L + new Random().nextInt(1000));
        if (!Files.exists(dir.resolve("traced.stop")) || !process.isAlive()) {
            process.destroy();
            throw new IllegalStateException("The script solo.sh was not waiting for the agent after the end of its window");
        }
        final List<ProcessHandle> descendants = process.descendants().collect(Collectors.toList());
        process.destroy();
        final long ended = System.nanoTime() + TimeUnit.SECONDS.toNanos(20L);
        while (descendants.stream().anyMatch(ProcessHandle::isAlive) && System.nanoTime() < ended) {
            Thread.sleep(100L);
        }
        final List<ProcessHandle> alive = descendants.stream().filter(ProcessHandle::isAlive).collect(Collectors.toList());
        alive.forEach(ProcessHandle::destroyForcibly);
        MatcherAssert.assertThat(
            "A process that solo.sh started was still alive 20 seconds after solo.sh was stopped",
            alive,
            Matchers.empty()
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void explainsProgramThatStoppedBeforeAgentWroteWindow(@TempDir final Path dir) throws Exception {
        SoloTest.status(
            SoloTest.builder(
                dir, Paths.get("src/main/profiling/solo.sh").toAbsolutePath().toString(), 2 + new Random().nextInt(2),
                String.format("exit %d", 1 + new Random().nextInt(100))
            )
        );
        MatcherAssert.assertThat(
            "The run did not say that its program stopped before the agent wrote the window",
            new String(Files.readAllBytes(dir.resolve("solo.log")), StandardCharsets.UTF_8),
            Matchers.containsString(
                String.format(
                    "The program of %s stopped before its agent wrote %s, see %s",
                    dir.resolve("program.jar"), dir.resolve("traced.window.csv"), dir.resolve("traced.log")
                )
            )
        );
    }

    private static int status(final Path dir, final int window, final long span) throws Exception {
        return SoloTest.status(
            SoloTest.builder(
                dir, Paths.get("src/main/profiling/solo.sh").toAbsolutePath().toString(), window,
                SoloTest.written(span)
            )
        );
    }

    private static String written(final long span) {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        return String.join(
            "\n",
            String.format(
                "printf 'start,stop,bytes\\n%d,%d,%d\\n' > \"${prefix}.window.csv.tmp\"",
                opened, opened + span, new Random().nextInt(1_000_000)
            ),
            "mv \"${prefix}.window.csv.tmp\" \"${prefix}.window.csv\""
        );
    }

    private static ProcessBuilder builder(final Path dir, final String script, final int window, final String agent)
        throws IOException {
        final Path java = dir.resolve("bin/java");
        Files.createDirectories(java.getParent());
        Files.write(
            java,
            String.join(
                "\n",
                "#!/usr/bin/env bash",
                "prefix=\"${FLAGS}\"",
                "while [ ! -e \"${prefix}.stop\" ]; do sleep 0.1; done",
                agent,
                "sleep 600",
                ""
            ).getBytes(StandardCharsets.UTF_8)
        );
        Files.setPosixFilePermissions(java, PosixFilePermissions.fromString("rwxr-xr-x"));
        final Path prefix = dir.resolve("traced");
        final ProcessBuilder builder = new ProcessBuilder(
            script,
            dir.resolve("program.jar").toString(),
            prefix.toString()
        ).redirectErrorStream(true).redirectOutput(dir.resolve("solo.log").toFile());
        builder.environment().put(
            "PATH",
            String.join(File.pathSeparator, java.getParent().toString(), builder.environment().get("PATH"))
        );
        builder.environment().put("WARMUP", "0");
        builder.environment().put("WINDOW", Integer.toString(window));
        builder.environment().put("FLAGS", prefix.toString());
        return builder;
    }

    private static String terminal() {
        return String.join(
            "\n",
            "import os, pty, select, signal, sys, time",
            "pid, fd = pty.fork()",
            "if pid == 0:",
            "    os.execvp('bash', ['bash', '-c', 'stty tostop && exec \"$@\"', 'bash'] + sys.argv[1:])",
            "out = b''",
            "done = 0",
            "deadline = time.monotonic() + 80",
            "while not done and time.monotonic() < deadline:",
            "    if select.select([fd], [], [], 0.1)[0]:",
            "        try:",
            "            out += os.read(fd, 4096)",
            "        except OSError:",
            "            pass",
            "    done, status = os.waitpid(pid, os.WNOHANG)",
            "if not done:",
            "    os.kill(pid, signal.SIGKILL)",
            "    done, status = os.waitpid(pid, 0)",
            "while select.select([fd], [], [], 0.2)[0]:",
            "    try:",
            "        chunk = os.read(fd, 4096)",
            "    except OSError:",
            "        break",
            "    if not chunk:",
            "        break",
            "    out += chunk",
            "sys.stdout.buffer.write(out + b'\\nexit %d\\n' % os.waitstatus_to_exitcode(status))",
            ""
        );
    }

    private static int status(final ProcessBuilder builder) throws Exception {
        final Process process = builder.start();
        if (!process.waitFor(90L, TimeUnit.SECONDS)) {
            process.destroy();
            throw new IllegalStateException("The script solo.sh did not stop in 90 seconds");
        }
        return process.exitValue();
    }
}
