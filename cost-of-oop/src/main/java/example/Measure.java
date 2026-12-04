package example;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import org.openjdk.jmh.results.RunResult;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.OptionsBuilder;
import org.openjdk.jmh.runner.options.TimeValue;

/**
 * Command line entry that times the two loops of the motivating example with JMH, once with
 * the default flags of the JVM and once without escape analysis, and saves the timings
 * together with the settings and the JVM that produced them.
 */
public final class Measure {

    public static void main(final String... args) throws IOException, RunnerException {
        final int forks = 3;
        final int warmups = 5;
        final int iterations = 5;
        final int seconds = 1;
        final Properties timings = new Properties();
        timings.setProperty(
            "jvm",
            String.format(
                "%s (build %s, %s)",
                System.getProperty("java.vendor.version", System.getProperty("java.vm.name")),
                System.getProperty("java.runtime.version"),
                System.getProperty("os.arch")
            )
        );
        timings.setProperty("forks", String.valueOf(forks));
        timings.setProperty("warmups", String.valueOf(warmups));
        timings.setProperty("iterations", String.valueOf(iterations));
        timings.setProperty("seconds", String.valueOf(seconds));
        final Map<String, String[]> runs = Map.of(
            "", new String[0],
            "-noescape", new String[] {"-XX:-DoEscapeAnalysis"}
        );
        for (final Map.Entry<String, String[]> run : runs.entrySet()) {
            for (
                final RunResult result : new Runner(
                    new OptionsBuilder()
                        .include(String.format("%s\\.", Loops.class.getName()))
                        .forks(forks)
                        .warmupIterations(warmups)
                        .warmupTime(TimeValue.seconds(seconds))
                        .measurementIterations(iterations)
                        .measurementTime(TimeValue.seconds(seconds))
                        .jvmArgsAppend(run.getValue())
                        .build()
                ).run()
            ) {
                final String method = result.getParams().getBenchmark()
                    .replaceAll(".*\\.", "");
                timings.setProperty(
                    String.format(
                        "%s%s",
                        method.replaceAll("([a-z])([A-Z])", "$1-$2").toLowerCase(Locale.ROOT),
                        run.getKey()
                    ),
                    String.valueOf(result.getPrimaryResult().getScore())
                );
            }
        }
        try (Writer writer = Files.newBufferedWriter(Paths.get(args[0]), StandardCharsets.UTF_8)) {
            timings.store(writer, "Timings of the motivating example, in milliseconds");
        }
    }
}
