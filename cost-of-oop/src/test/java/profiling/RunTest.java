package profiling;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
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
                "echo 'timeStamp,elapsed,label' > \"${jtl}\"",
                "sleep 4",
                "while true; do echo '1796611367837,7,Приём' >> \"${jtl}\"; sleep 0.1; done",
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
            RunTest.plan(dir, 1).toString(),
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
            RunTest.plan(dir, 1).toString(),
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

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsRequestThatFailedAtStartOfWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        MatcherAssert.assertThat(
            "The run did not fail, though a request failed in the first millisecond of its window",
            RunTest.status(
                dir, 1, opened, 1L + new Random().nextInt(2000),
                RunTest.sample(opened, "Оплата", "false")
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsRequestThatFailedAtEndOfWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1 + new Random().nextInt(2000);
        MatcherAssert.assertThat(
            "The run did not fail, though a request failed in the last millisecond of its window",
            RunTest.status(dir, 1, opened, span, RunTest.sample(opened + span, "Оплата", "false")),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsRequestThatFailedMillisecondBeforeWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        MatcherAssert.assertThat(
            "The run failed, though its only failed request started before its window",
            RunTest.status(
                dir, 1, opened, 1L + new Random().nextInt(2000),
                RunTest.sample(opened - 1L, "Оплата", "false")
            ),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsRequestThatFailedMillisecondAfterWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1 + new Random().nextInt(2000);
        MatcherAssert.assertThat(
            "The run failed, though its only failed request started after its window",
            RunTest.status(dir, 1, opened, span, RunTest.sample(opened + span + 1L, "Оплата", "false")),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsRequestThatIsNotMarkedAsSuccessful(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1 + new Random().nextInt(2000);
        MatcherAssert.assertThat(
            "The run did not fail, though a request inside its window is marked neither as true nor as false",
            RunTest.status(
                dir, 1, opened, span,
                RunTest.sample(
                    opened + new Random().nextInt(span),
                    "Оплата",
                    String.format("истина-%d", new Random().nextInt(1000))
                )
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void namesRequestThatFailedInsideWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1 + new Random().nextInt(2000);
        final int number = new Random().nextInt(1000);
        RunTest.status(
            dir, 1, opened, span,
            RunTest.sample(
                opened + new Random().nextInt(span),
                String.format("\"Поиск \"\"владельцев\"\", №%d\"", number),
                "false"
            )
        );
        MatcherAssert.assertThat(
            "The run did not name the request that failed inside its window",
            new String(Files.readAllBytes(dir.resolve("run.log")), StandardCharsets.UTF_8),
            Matchers.containsString(
                String.format("The request 'Поиск \"владельцев\", №%d' failed inside the window", number)
            )
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsFailedRequestWithCommasInItsLabel(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1 + new Random().nextInt(2000);
        MatcherAssert.assertThat(
            "The run did not fail, though a request with commas in its label failed inside its window",
            RunTest.status(
                dir, 1, opened, span,
                RunTest.sample(
                    opened + new Random().nextInt(span),
                    String.format("\"Оплата,,,,,true,%d\"", new Random().nextInt(1000)),
                    "false"
                )
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsServedRequestWithCommasInItsLabel(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1 + new Random().nextInt(2000);
        MatcherAssert.assertThat(
            "The run failed, though the request with commas in its label was served inside its window",
            RunTest.status(
                dir, 1, opened, span,
                RunTest.sample(
                    opened + new Random().nextInt(span),
                    String.format("\"Оплата, №%d\"", new Random().nextInt(1000)),
                    "true"
                )
            ),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsFailureOfManyLinesBeforeWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        MatcherAssert.assertThat(
            "The run failed, though the request whose failure takes many lines started before its window",
            RunTest.status(
                dir, 1, opened, 1L + new Random().nextInt(2000),
                String.join(
                    "\n",
                    String.format(
                        "%d,3,Оплата,500,\"Server \"\"Error\"\", sorry\",Single User 1-1,,false,\"Test failed: code expected to equal /",
                        opened - 1L - new Random().nextInt(1000)
                    ),
                    "",
                    "****** received  : [[[500]]]",
                    "",
                    "****** comparison: [[[204]]]",
                    "",
                    "/\",135,220,1,1,http://localhost/,3,0,0"
                )
            ),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsRequestThatLoadDidNotFinishWritingInsideWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1 + new Random().nextInt(2000);
        MatcherAssert.assertThat(
            "The run did not fail, though the last request inside its window is cut in the middle of a quoted field",
            RunTest.status(
                dir, 1, opened, span,
                String.format(
                    "%d,3,Оплата,500,\"Server %d",
                    opened + new Random().nextInt(span), new Random().nextInt(1000)
                )
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsRequestThatLoadDidNotFinishWritingAfterWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1 + new Random().nextInt(2000);
        MatcherAssert.assertThat(
            "The run failed, though the last request, cut in the middle of a quoted field, started after its window",
            RunTest.status(
                dir, 1, opened, span,
                String.format(
                    "%d,3,Оплата,500,\"Server %d",
                    opened + span + 1L, new Random().nextInt(1000)
                )
            ),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsSampleWithoutTimeStamp(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run did not fail, though nobody can tell whether a sample without a time stamp is inside its window",
            RunTest.status(
                dir, 1, 1_796_611_367_837L + new Random().nextInt(1_000_000), 1L + new Random().nextInt(2000),
                String.format("вчера-%d,3,Оплата,200,OK,Single User 1-1,text,true", new Random().nextInt(1000))
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsWindowWithoutRequests(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1 + new Random().nextInt(2000);
        MatcherAssert.assertThat(
            "The run did not fail, though the load recorded no request inside its window",
            RunTest.loaded(
                dir, 1, 0, 1, opened, span,
                Stream.concat(
                    RunTest.recorded(
                        Stream.of(
                            RunTest.sample(opened - 1L - new Random().nextInt(1000), "Приём", "true"),
                            RunTest.sample(opened + span + 1L + new Random().nextInt(1000), "Приём", "true")
                        )
                    ),
                    Stream.of("sleep 600")
                )
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void explainsWindowWithoutRequests(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1 + new Random().nextInt(2000);
        RunTest.loaded(
            dir, 1, 0, 1, opened, span,
            Stream.concat(
                RunTest.recorded(
                    Stream.of(
                        RunTest.sample(opened - 1L - new Random().nextInt(1000), "Приём", "true"),
                        RunTest.sample(opened + span + 1L + new Random().nextInt(1000), "Приём", "true")
                    )
                ),
                Stream.of("sleep 600")
            )
        );
        MatcherAssert.assertThat(
            "The run did not say that the load recorded no request inside its window",
            new String(Files.readAllBytes(dir.resolve("run.log")), StandardCharsets.UTF_8).trim(),
            Matchers.equalTo(
                String.format(
                    "JMeter recorded no request inside the window of %s, see %s",
                    dir.resolve("start.sh"), dir.resolve("probed.jtl")
                )
            )
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsLoadThatRecordsNoLabels(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        MatcherAssert.assertThat(
            "The run did not fail, though nobody can tell when a load without labels went once through its plan",
            RunTest.loaded(
                dir, 1, 0, 1, opened, 1L + new Random().nextInt(2000),
                Stream.of(
                    "cat > \"${jtl}\" << 'EOF'",
                    "timeStamp,elapsed,success,threadName",
                    String.format("%d,%d,true,Пользователь 1-1", opened, new Random().nextInt(100)),
                    String.format("%d,%d,true,Пользователь 1-1", opened + 1L, new Random().nextInt(100)),
                    "EOF",
                    "sleep 600"
                )
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void explainsLoadThatRecordsNoLabels(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        RunTest.loaded(
            dir, 1, 0, 1, opened, 1L + new Random().nextInt(2000),
            Stream.of(
                "cat > \"${jtl}\" << 'EOF'",
                "timeStamp,elapsed,success,threadName",
                String.format("%d,%d,true,Пользователь 1-1", opened, new Random().nextInt(100)),
                String.format("%d,%d,true,Пользователь 1-1", opened + 1L, new Random().nextInt(100)),
                "EOF",
                "sleep 600"
            )
        );
        MatcherAssert.assertThat(
            "The run did not say that the load recorded no labels",
            new String(Files.readAllBytes(dir.resolve("run.log")), StandardCharsets.UTF_8).trim(),
            Matchers.equalTo(
                String.format(
                    "The header of %s has no column label, so we cannot tell when JMeter went once through the plan of %s",
                    dir.resolve("probed.jtl"), dir.resolve("start.sh")
                )
            )
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void explainsLoadThatStoppedBeforeWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1 + new Random().nextInt(2000);
        RunTest.loaded(
            dir, 1, 6, 1, opened, span,
            Stream.concat(
                RunTest.recorded(
                    Stream.of(
                        RunTest.sample(opened + ThreadLocalRandom.current().nextLong(span + 1L), "Приём", "true"),
                        RunTest.sample(opened + ThreadLocalRandom.current().nextLong(span + 1L), "Приём", "true")
                    )
                ),
                Stream.of("sleep 3")
            )
        );
        MatcherAssert.assertThat(
            "The run did not say that the load stopped before its window opened",
            new String(Files.readAllBytes(dir.resolve("run.log")), StandardCharsets.UTF_8),
            Matchers.containsString(
                String.format(
                    "JMeter stopped before the window of %s opened, see %s",
                    dir.resolve("start.sh"), dir.resolve("probed.jmeter.log")
                )
            )
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void explainsLoadThatStoppedInsideWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1 + new Random().nextInt(2000);
        RunTest.loaded(
            dir, 1, 0, 1, opened, span,
            Stream.concat(
                RunTest.recorded(
                    Stream.of(
                        RunTest.sample(opened + ThreadLocalRandom.current().nextLong(span + 1L), "Приём", "true"),
                        RunTest.sample(opened + ThreadLocalRandom.current().nextLong(span + 1L), "Приём", "true")
                    )
                ),
                Stream.of("for _ in $(seq 1 600); do [ -e \"${jtl%.jtl}.start\" ] && break; sleep 0.1; done")
            )
        );
        MatcherAssert.assertThat(
            "The run did not say that the load stopped before its window closed",
            new String(Files.readAllBytes(dir.resolve("run.log")), StandardCharsets.UTF_8),
            Matchers.containsString(
                String.format(
                    "JMeter stopped before the window of %s closed, see %s",
                    dir.resolve("start.sh"), dir.resolve("probed.jmeter.log")
                )
            )
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsThreadWhoseRequestNeverEndsAfterWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1000 + new Random().nextInt(1000);
        MatcherAssert.assertThat(
            "The run did not fail, though one thread of the load never ended the request it made when its window closed",
            RunTest.loaded(
                dir, 2, 0, 1, opened, span,
                Stream.concat(
                    RunTest.recorded(
                        Stream.of(
                            RunTest.sample(opened + new Random().nextInt(span / 2), 3L, "Выборка", "true", "Single User 1-1"),
                            RunTest.sample(opened + span + 1L + new Random().nextInt(1000), 7L, "Выборка", "true", "Single User 1-1"),
                            RunTest.sample(
                                opened + new Random().nextInt(span / 2), new Random().nextInt(span / 2),
                                "Обновление", "true", "Single User 1-2"
                            )
                        )
                    ),
                    Stream.of("sleep 600")
                )
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsThreadThatNeverWroteSample(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1000 + new Random().nextInt(1000);
        MatcherAssert.assertThat(
            "The run did not fail, though one thread of the load never wrote a sample",
            RunTest.loaded(
                dir, 3, 0, 1, opened, span,
                Stream.concat(
                    RunTest.recorded(
                        Stream.of(
                            RunTest.sample(opened + new Random().nextInt(span), 3L, "Выборка", "true", "Single User 1-1"),
                            RunTest.sample(opened + span + 1L + new Random().nextInt(1000), 7L, "Выборка", "true", "Single User 1-1"),
                            RunTest.sample(opened + new Random().nextInt(span), 5L, "Выборка", "true", "Single User 1-3"),
                            RunTest.sample(opened + span + 1L + new Random().nextInt(1000), 9L, "Выборка", "true", "Single User 1-3")
                        )
                    ),
                    Stream.of("sleep 600")
                )
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void explainsRequestThatNeverEndsAfterWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1000 + new Random().nextInt(1000);
        RunTest.loaded(
            dir, 1, 0, 1, opened, span,
            Stream.concat(
                RunTest.recorded(
                    Stream.of(
                        RunTest.sample(opened + new Random().nextInt(span / 4), 3L, "Обновление", "true", "Single User 1-1"),
                        RunTest.sample(
                            opened + span / 4 + new Random().nextInt(span / 4), new Random().nextInt(span / 2),
                            "Обновление", "true", "Single User 1-1"
                        )
                    )
                ),
                Stream.of("sleep 600")
            )
        );
        MatcherAssert.assertThat(
            "The run did not say that a request of the load never ended after its window",
            new String(Files.readAllBytes(dir.resolve("run.log")), StandardCharsets.UTF_8).trim(),
            Matchers.equalTo(
                String.format(
                    "A request of JMeter did not end in 30 seconds after the window of %s closed, see %s",
                    dir.resolve("start.sh"), dir.resolve("probed.jtl")
                )
            )
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsRequestOfWindowThatFailedAfterWindowClosed(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1000 + new Random().nextInt(1000);
        MatcherAssert.assertThat(
            "The run did not fail, though a request that started inside its window failed after the window closed",
            RunTest.loaded(
                dir, 1, 0, 1, opened, span,
                Stream.concat(
                    RunTest.recorded(
                        Stream.of(
                            RunTest.sample(opened + new Random().nextInt(span / 4), 3L, "Оплата", "true", "Single User 1-1"),
                            RunTest.sample(opened + span / 4 + new Random().nextInt(span / 4), 5L, "Оплата", "true", "Single User 1-1")
                        )
                    ),
                    Stream.of(
                        "for _ in $(seq 1 600); do [ -e \"${jtl%.jtl}.window.csv\" ] && break; sleep 0.1; done",
                        "sleep 3",
                        String.format(
                            "echo '%s' >> \"${jtl}\"",
                            RunTest.sample(
                                opened + span - new Random().nextInt(span / 2), 30_000L + new Random().nextInt(50),
                                "Оплата", "false", "Single User 1-1"
                            )
                        ),
                        "sleep 600"
                    )
                )
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsRequestOfWindowThatEndedAfterWindowClosed(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1000 + new Random().nextInt(1000);
        MatcherAssert.assertThat(
            "The run failed, though the request that started inside its window ended well after the window closed",
            RunTest.loaded(
                dir, 1, 0, 1, opened, span,
                Stream.concat(
                    RunTest.recorded(
                        Stream.of(
                            RunTest.sample(opened + new Random().nextInt(span / 4), 3L, "Оплата", "true", "Single User 1-1"),
                            RunTest.sample(opened + span / 4 + new Random().nextInt(span / 4), 5L, "Оплата", "true", "Single User 1-1")
                        )
                    ),
                    Stream.of(
                        "for _ in $(seq 1 600); do [ -e \"${jtl%.jtl}.window.csv\" ] && break; sleep 0.1; done",
                        "sleep 3",
                        String.format(
                            "echo '%s' >> \"${jtl}\"",
                            RunTest.sample(
                                opened + span - new Random().nextInt(span / 2), 3000L + new Random().nextInt(5000),
                                "Оплата", "true", "Single User 1-1"
                            )
                        ),
                        "sleep 600"
                    )
                )
            ),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsPlanThatStartsNoThreads(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final int span = 1000 + new Random().nextInt(1000);
        MatcherAssert.assertThat(
            "The run did not fail, though its plan starts no thread of the load",
            RunTest.loaded(
                dir, 0, 0, 1, opened, span,
                Stream.concat(
                    RunTest.recorded(
                        Stream.of(
                            RunTest.sample(opened + new Random().nextInt(span), 3L, "Выборка", "true", "Single User 1-1"),
                            RunTest.sample(opened + span + 1L + new Random().nextInt(1000), 7L, "Выборка", "true", "Single User 1-1")
                        )
                    ),
                    Stream.of("sleep 600")
                )
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void startsProgramOnJavaOfGraal(@TempDir final Path dir) throws Exception {
        final Path java = RunTest.script(
            dir.resolve(String.format("grààl-%d/bin/java", new Random().nextInt(1000))), "#!/usr/bin/env bash\n"
        );
        RunTest.graal(
            dir, java.getParent().getParent().toString(),
            "echo 'Using \"Graal Community compiler\" loaded from a Native Image shared library'"
        );
        MatcherAssert.assertThat(
            "The program did not start on the java of Graal",
            new String(Files.readAllBytes(dir.resolve("graal.java")), StandardCharsets.UTF_8).trim(),
            Matchers.equalTo(java.toString())
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void pointsHomeOfJavaAtGraal(@TempDir final Path dir) throws Exception {
        final Path java = RunTest.script(
            dir.resolve(String.format("grààl-%d/bin/java", new Random().nextInt(1000))), "#!/usr/bin/env bash\n"
        );
        RunTest.graal(
            dir, java.getParent().getParent().toString(),
            "echo 'Using \"Graal Community compiler\" loaded from a Native Image shared library'"
        );
        MatcherAssert.assertThat(
            "The program did not find Graal in the home of Java",
            new String(Files.readAllBytes(dir.resolve("graal.home")), StandardCharsets.UTF_8).trim(),
            Matchers.equalTo(java.getParent().getParent().toString())
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void leavesLoadOnJavaOfPath(@TempDir final Path dir) throws Exception {
        final Path java = RunTest.script(
            dir.resolve(String.format("grààl-%d/bin/java", new Random().nextInt(1000))), "#!/usr/bin/env bash\n"
        );
        RunTest.graal(
            dir, java.getParent().getParent().toString(),
            "echo 'Using \"Graal Community compiler\" loaded from a Native Image shared library'"
        );
        MatcherAssert.assertThat(
            "The load moved to the java of Graal together with the program",
            new String(Files.readAllBytes(dir.resolve("graal.jtl.java")), StandardCharsets.UTF_8).trim(),
            Matchers.not(Matchers.equalTo(java.toString()))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void asksJvmToCompileWithGraal(@TempDir final Path dir) throws Exception {
        RunTest.graal(
            dir,
            RunTest.script(
                dir.resolve(String.format("grààl-%d/bin/java", new Random().nextInt(1000))), "#!/usr/bin/env bash\n"
            ).getParent().getParent().toString(),
            "echo 'Using \"Graal Community compiler\" loaded from a Native Image shared library'"
        );
        MatcherAssert.assertThat(
            "The flags of the program did not ask its JVM to compile with Graal and to say so",
            new String(Files.readAllBytes(dir.resolve("graal.flags")), StandardCharsets.UTF_8),
            Matchers.startsWith("-XX:+UseJVMCICompiler -Djdk.graal.ShowConfiguration=info ")
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsProgramWhoseJvmCompilesWithGraal(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run failed, though the JVM of the program said that it compiles with Graal",
            RunTest.graal(
                dir,
                RunTest.script(
                    dir.resolve(String.format("grààl-%d/bin/java", new Random().nextInt(1000))), "#!/usr/bin/env bash\n"
                ).getParent().getParent().toString(),
                "echo 'Using \"Graal Community compiler\" loaded from a Native Image shared library'"
            ),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsProgramWhoseJvmDoesNotCompileWithGraal(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run did not fail, though the JVM of the program never said that it compiles with Graal",
            RunTest.graal(
                dir,
                RunTest.script(
                    dir.resolve(String.format("grààl-%d/bin/java", new Random().nextInt(1000))), "#!/usr/bin/env bash\n"
                ).getParent().getParent().toString(),
                "echo 'OpenJDK 64-Bit Server VM warning: nothing to say'"
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsGraalThatCompilesOnHeapOfProgram(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run did not fail, though Graal ran as Java code that allocates on the heap of the program",
            RunTest.graal(
                dir,
                RunTest.script(
                    dir.resolve(String.format("grààl-%d/bin/java", new Random().nextInt(1000))), "#!/usr/bin/env bash\n"
                ).getParent().getParent().toString(),
                "echo 'Using \"Graal Community compiler\" loaded from class files'"
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void rejectsHomeOfGraalWithoutJava(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The run did not fail, though the home of Graal holds no java",
            RunTest.graal(
                dir, dir.resolve(String.format("grààl-%d", new Random().nextInt(1000))).toString(),
                "echo 'Using \"Graal Community compiler\" loaded from a Native Image shared library'"
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void keepsProgramOnJavaOfPathWithoutGraal(@TempDir final Path dir) throws Exception {
        RunTest.graal(dir, "", "echo 'OpenJDK 64-Bit Server VM warning: nothing to say'");
        MatcherAssert.assertThat(
            "The program left the java of the path, though nobody asked for Graal",
            new String(Files.readAllBytes(dir.resolve("graal.java")), StandardCharsets.UTF_8),
            Matchers.equalTo(new String(Files.readAllBytes(dir.resolve("graal.jtl.java")), StandardCharsets.UTF_8))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void keepsFlagsOfProgramWithoutGraal(@TempDir final Path dir) throws Exception {
        RunTest.graal(dir, "", "echo 'OpenJDK 64-Bit Server VM warning: nothing to say'");
        MatcherAssert.assertThat(
            "The flags of the program changed, though nobody asked for Graal",
            new String(Files.readAllBytes(dir.resolve("graal.flags")), StandardCharsets.UTF_8).trim(),
            Matchers.equalTo(dir.resolve("graal").toString())
        );
    }

    private static int graal(final Path dir, final String home, final String says) throws Exception {
        final int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final Path jmeter = RunTest.script(
            dir.resolve("jmeter/bin/jmeter"),
            String.join(
                "\n",
                "#!/usr/bin/env bash",
                "while [ $# -gt 0 ]; do [ \"$1\" = -l ] && jtl=$2; shift; done",
                "command -v java > \"${jtl}.java\"",
                "cat > \"${jtl}\" << 'EOF'",
                "timeStamp,elapsed,label,responseCode,responseMessage,threadName,dataType,success,failureMessage,bytes,sentBytes,grpThreads,allThreads,URL,Latency,IdleTime,Connect",
                RunTest.sample(opened + ThreadLocalRandom.current().nextLong(1000L), "Приём", "true"),
                RunTest.sample(opened + ThreadLocalRandom.current().nextLong(1000L), "Приём", "true"),
                RunTest.sample(opened + 1001L + new Random().nextInt(1000), "Приём", "true"),
                "EOF",
                "sleep 600",
                ""
            )
        );
        final Path start = RunTest.script(
            dir.resolve("start.sh"),
            String.join(
                "\n",
                "#!/usr/bin/env bash",
                "prefix=\"${FLAGS##* }\"",
                "echo \"${FLAGS}\" > \"${prefix}.flags\"",
                "echo \"${JAVA_HOME}\" > \"${prefix}.home\"",
                "command -v java > \"${prefix}.java\"",
                says,
                String.format(
                    "python3 -c 'import socket,time; s=socket.socket(); s.bind((\"127.0.0.1\", %d)); s.listen(); time.sleep(600)' &",
                    port
                ),
                "while [ ! -e \"${prefix}.stop\" ]; do sleep 0.1; done",
                String.format(
                    "printf 'start,stop,bytes\\n%d,%d,%d\\n' > \"${prefix}.window.csv.tmp\"",
                    opened, opened + 1000L, new Random().nextInt(1_000_000)
                ),
                "mv \"${prefix}.window.csv.tmp\" \"${prefix}.window.csv\"",
                "wait",
                ""
            )
        );
        final Path prefix = dir.resolve("graal");
        final ProcessBuilder builder = new ProcessBuilder(
            Paths.get("src/main/profiling/run.sh").toAbsolutePath().toString(),
            start.toString(),
            RunTest.plan(dir, 1).toString(),
            Integer.toString(port),
            prefix.toString()
        ).redirectErrorStream(true).redirectOutput(dir.resolve("run.log").toFile());
        builder.environment().put("JMETER", jmeter.getParent().getParent().toString());
        builder.environment().put("WARMUP", "0");
        builder.environment().put("WINDOW", "1");
        builder.environment().put("FLAGS", prefix.toString());
        builder.environment().put("GRAALVM", home);
        final Process process = builder.start();
        if (!process.waitFor(90L, TimeUnit.SECONDS)) {
            process.destroy();
            throw new IllegalStateException("The script run.sh did not stop in 90 seconds");
        }
        return process.exitValue();
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsWindowWhenStartedByRelativePath(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final long span = 1500L + new Random().nextInt(1000);
        MatcherAssert.assertThat(
            "The run failed, though only the path that started it was relative",
            RunTest.status(
                RunTest.builder(
                    "src/main/profiling/run.sh", dir, 1, 0, 2, RunTest.written(opened, span),
                    Stream.concat(
                        RunTest.recorded(
                            Stream.of(
                                RunTest.sample(opened + ThreadLocalRandom.current().nextLong(span + 1L), "Приём", "true"),
                                RunTest.sample(opened + span + 1L + new Random().nextInt(1000), "Приём", "true")
                            )
                        ),
                        Stream.of("sleep 600")
                    )
                )
            ),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsWindowWhenStartedByRelativePathThatCdpathAlsoFinds(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final long span = 1500L + new Random().nextInt(1000);
        final ProcessBuilder builder = RunTest.builder(
            "src/main/profiling/run.sh", dir, 1, 0, 2, RunTest.written(opened, span),
            Stream.concat(
                RunTest.recorded(
                    Stream.of(
                        RunTest.sample(opened + ThreadLocalRandom.current().nextLong(span + 1L), "Заказ", "true"),
                        RunTest.sample(opened + span + 1L + new Random().nextInt(1000), "Заказ", "true")
                    )
                ),
                Stream.of("sleep 600")
            )
        );
        builder.environment().put("CDPATH", ".");
        MatcherAssert.assertThat(
            "The run failed, though only the path that started it was relative and CDPATH held the current folder",
            RunTest.status(builder),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void leavesNoProcessBehindWhenStoppedWhileWaitingForAgent(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final Process process = RunTest.builder(
            Paths.get("src/main/profiling/run.sh").toAbsolutePath().toString(), dir, 1, 0, 2 + new Random().nextInt(2), "",
            Stream.concat(
                RunTest.recorded(
                    Stream.of(
                        RunTest.sample(opened, "Корзина", "true"),
                        RunTest.sample(opened + 1L + new Random().nextInt(1000), "Корзина", "true")
                    )
                ),
                Stream.of("sleep 600")
            )
        ).start();
        final long marked = System.nanoTime() + TimeUnit.SECONDS.toNanos(60L);
        while (!Files.exists(dir.resolve("probed.stop")) && System.nanoTime() < marked) {
            Thread.sleep(100L);
        }
        Thread.sleep(1500L + new Random().nextInt(1000));
        if (!Files.exists(dir.resolve("probed.stop")) || !process.isAlive()) {
            process.destroy();
            throw new IllegalStateException("The script run.sh was not waiting for the agent after the end of its window");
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
            "A process that run.sh started was still alive 20 seconds after run.sh was stopped",
            alive,
            Matchers.empty()
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void reportsLongWindowOnTerminalThatStopsBackgroundJobsWhenTheyWrite(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        final long span = 3001L + new Random().nextInt(1000);
        final ProcessBuilder builder = RunTest.builder(
            Paths.get("src/main/profiling/run.sh").toAbsolutePath().toString(), dir, 1, 0, 2,
            RunTest.written(opened, span),
            Stream.concat(
                RunTest.recorded(
                    Stream.of(
                        RunTest.sample(opened + ThreadLocalRandom.current().nextLong(span + 1L), "Оплата", "true"),
                        RunTest.sample(opened + span + 1L + new Random().nextInt(1000), "Оплата", "true")
                    )
                ),
                Stream.of("sleep 600")
            )
        );
        builder.command().addAll(0, Arrays.asList("python3", "-c", RunTest.terminal()));
        RunTest.status(builder);
        MatcherAssert.assertThat(
            "The run did not report its long window and fail with exit code 1 on a terminal with tostop",
            new String(Files.readAllBytes(dir.resolve("run.log")), StandardCharsets.UTF_8),
            Matchers.allOf(Matchers.containsString(" seconds instead of 2\r\n"), Matchers.endsWith("exit 1\n"))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void explainsProgramThatStoppedBeforeAgentWroteWindow(@TempDir final Path dir) throws Exception {
        final long opened = 1_796_611_367_837L + new Random().nextInt(1_000_000);
        RunTest.status(
            RunTest.builder(
                Paths.get("src/main/profiling/run.sh").toAbsolutePath().toString(), dir, 1, 0,
                2 + new Random().nextInt(2), String.format("exit %d", 1 + new Random().nextInt(100)),
                Stream.concat(
                    RunTest.recorded(
                        Stream.of(
                            RunTest.sample(opened, "Склад", "true"),
                            RunTest.sample(opened + 1L + new Random().nextInt(1000), "Склад", "true")
                        )
                    ),
                    Stream.of("sleep 600")
                )
            )
        );
        MatcherAssert.assertThat(
            "The run did not say that its program stopped before the agent wrote the window",
            new String(Files.readAllBytes(dir.resolve("run.log")), StandardCharsets.UTF_8),
            Matchers.containsString(
                String.format(
                    "The program of %s stopped before its agent wrote %s, see %s",
                    dir.resolve("start.sh"), dir.resolve("probed.window.csv"), dir.resolve("probed.log")
                )
            )
        );
    }

    private static int status(final Path dir, final int window, final long span) throws Exception {
        return RunTest.status(dir, window, 1_796_611_367_837L + new Random().nextInt(1_000_000), span);
    }

    private static int status(final Path dir, final int window, final long opened, final long span,
        final String... samples) throws Exception {
        return RunTest.loaded(
            dir, 1, 0, window, opened, span,
            Stream.concat(
                RunTest.recorded(
                    Stream.concat(
                        Stream.of(
                            RunTest.sample(opened + ThreadLocalRandom.current().nextLong(span + 1L), "Приём", "true"),
                            RunTest.sample(opened + ThreadLocalRandom.current().nextLong(span + 1L), "Приём", "true"),
                            RunTest.sample(opened + span + 1L + new Random().nextInt(1000), "Приём", "true")
                        ),
                        Arrays.stream(samples)
                    )
                ),
                Stream.of("sleep 600")
            )
        );
    }

    private static Stream<String> recorded(final Stream<String> samples) {
        return Stream.concat(
            Stream.concat(
                Stream.of(
                    "cat > \"${jtl}\" << 'EOF'",
                    "timeStamp,elapsed,label,responseCode,responseMessage,threadName,dataType,success,failureMessage,bytes,sentBytes,grpThreads,allThreads,URL,Latency,IdleTime,Connect"
                ),
                samples
            ),
            Stream.of("EOF")
        );
    }

    private static int loaded(final Path dir, final int threads, final int warmup, final int window,
        final long opened, final long span, final Stream<String> load) throws Exception {
        return RunTest.status(
            RunTest.builder(
                Paths.get("src/main/profiling/run.sh").toAbsolutePath().toString(),
                dir, threads, warmup, window, RunTest.written(opened, span), load
            )
        );
    }

    private static String written(final long opened, final long span) {
        return String.join(
            "\n",
            String.format(
                "printf 'start,stop,bytes\\n%d,%d,%d\\n' > \"${prefix}.window.csv.tmp\"",
                opened, opened + span, new Random().nextInt(1_000_000)
            ),
            "mv \"${prefix}.window.csv.tmp\" \"${prefix}.window.csv\""
        );
    }

    private static ProcessBuilder builder(final String script, final Path dir, final int threads, final int warmup,
        final int window, final String agent, final Stream<String> load) throws IOException {
        final int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        final Path jmeter = RunTest.script(
            dir.resolve("jmeter/bin/jmeter"),
            Stream.concat(
                Stream.concat(
                    Stream.of(
                        "#!/usr/bin/env bash",
                        "while [ $# -gt 0 ]; do [ \"$1\" = -l ] && jtl=$2; shift; done"
                    ),
                    load
                ),
                Stream.of("")
            ).collect(Collectors.joining("\n"))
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
                "while [ ! -e \"${prefix}.stop\" ]; do sleep 0.1; done",
                agent,
                "wait",
                ""
            )
        );
        final Path prefix = dir.resolve("probed");
        final ProcessBuilder builder = new ProcessBuilder(
            script,
            start.toString(),
            RunTest.plan(dir, threads).toString(),
            Integer.toString(port),
            prefix.toString()
        ).redirectErrorStream(true).redirectOutput(dir.resolve("run.log").toFile());
        builder.environment().put("JMETER", jmeter.getParent().getParent().toString());
        builder.environment().put("WARMUP", Integer.toString(warmup));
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
            throw new IllegalStateException("The script run.sh did not stop in 90 seconds");
        }
        return process.exitValue();
    }

    private static String sample(final long stamp, final String label, final String success) {
        return RunTest.sample(stamp, new Random().nextInt(100), label, success, "Single User 1-1");
    }

    private static String sample(final long stamp, final long elapsed, final String label, final String success,
        final String thread) {
        return String.format(
            "%d,%d,%s,200,OK,%s,text,%s,,%d,%d,1,1,http://localhost/,%d,0,0",
            stamp, elapsed, label, thread, success,
            new Random().nextInt(10_000), new Random().nextInt(1000), new Random().nextInt(100)
        );
    }

    private static Path plan(final Path dir, final int threads) throws IOException {
        final Path path = dir.resolve("plan.jmx");
        Files.write(
            path,
            String.join(
                "\n",
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?>",
                "<jmeterTestPlan version=\"1.2\" properties=\"5.0\" jmeter=\"5.6.3\">",
                "  <hashTree>",
                "    <ThreadGroup guiclass=\"ThreadGroupGui\" testclass=\"ThreadGroup\" testname=\"Покупатели\" enabled=\"true\">",
                String.format("      <stringProp name=\"ThreadGroup.num_threads\">%d</stringProp>", threads),
                "      <stringProp name=\"ThreadGroup.ramp_time\">1</stringProp>",
                "    </ThreadGroup>",
                "  </hashTree>",
                "</jmeterTestPlan>",
                ""
            ).getBytes(StandardCharsets.UTF_8)
        );
        return path;
    }

    private static Path script(final Path path, final String text) throws IOException {
        Files.createDirectories(path.getParent());
        Files.write(path, text.getBytes(StandardCharsets.UTF_8));
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rwxr-xr-x"));
        return path;
    }
}
