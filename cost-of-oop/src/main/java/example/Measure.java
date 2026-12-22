package example;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import org.openjdk.jmh.profile.GCProfiler;
import org.openjdk.jmh.results.RunResult;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.OptionsBuilder;
import org.openjdk.jmh.runner.options.TimeValue;

/**
 * Command line entry that measures with JMH the bytes that one iteration of each loop of the
 * motivating example allocates, once with the default flags of the JVM and once without escape
 * analysis, and saves them together with the settings and the JVM that produced them.
 */
public final class Measure {

    public static void main(final String... args) throws IOException, RunnerException {
        final int forks = 3;
        final int warmups = 5;
        final int iterations = 5;
        final int seconds = 1;
        final Properties allocations = new Properties();
        allocations.setProperty(
            "jvm",
            String.format(
                "%s (build %s, %s)",
                System.getProperty("java.vendor.version", System.getProperty("java.vm.name")),
                System.getProperty("java.runtime.version"),
                System.getProperty("os.arch")
            )
        );
        allocations.setProperty("forks", String.valueOf(forks));
        allocations.setProperty("warmups", String.valueOf(warmups));
        allocations.setProperty("iterations", String.valueOf(iterations));
        allocations.setProperty("seconds", String.valueOf(seconds));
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
                        .addProfiler(GCProfiler.class)
                        .jvmArgsAppend(run.getValue())
                        .build()
                ).run()
            ) {
                final String method = result.getParams().getBenchmark()
                    .replaceAll(".*\\.", "");
                allocations.setProperty(
                    String.format(
                        "%s%s",
                        method.replaceAll("([a-z])([A-Z])", "$1-$2").toLowerCase(Locale.ROOT),
                        run.getKey()
                    ),
                    String.valueOf(
                        result.getSecondaryResults().get("gc.alloc.rate.norm").getScore()
                    )
                );
            }
        }
        try (Writer writer = Files.newBufferedWriter(Paths.get(args[0]), StandardCharsets.UTF_8)) {
            allocations.store(
                writer, "Allocations of the motivating example, in bytes per iteration of a loop"
            );
        }
    }
}
