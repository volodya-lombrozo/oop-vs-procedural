package filter.runs;

import filter.workload.Profile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class TracesTest {

    @Test
    void readsOnlyRunsThatBuildAskedFor(@TempDir final Path dir) throws IOException {
        final long calls = 2 * ThreadLocalRandom.current().nextLong(1, 10_000);
        Files.write(
            dir.resolve("traced-1.methods.csv"),
            String.format("class,method,descriptor,calls%nü.V,w,()V,%d%n", calls).getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("traced-2.methods.csv"),
            String.format("class,method,descriptor,calls%nü.V,w,()V,%d%n", calls).getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("traced-3.methods.csv"),
            "class,method,descriptor,calls\nü.V,w,()V,999999999\n".getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not leave out the run that the build did not ask for",
            new Profile(new Traces(dir, 2)).counts().get("ü.V.w()V"),
            Matchers.equalTo(calls)
        );
    }

    @Test
    void readsTraceUnderDefaultLocaleWithNativeDigits(@TempDir final Path dir) throws IOException {
        final long calls = ThreadLocalRandom.current().nextLong(1, 10_000);
        Files.write(
            dir.resolve("traced-1.methods.csv"),
            String.format(Locale.ROOT, "class,method,descriptor,calls%nö.Ä,ü,()V,%d%n", calls)
                .getBytes(StandardCharsets.UTF_8)
        );
        final Locale origin = Locale.getDefault();
        final Long count;
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"));
            count = new Profile(new Traces(dir, 1)).counts().get("ö.Ä.ü()V");
        } finally {
            Locale.setDefault(origin);
        }
        MatcherAssert.assertThat(
            "does not read the trace of a run under a default locale with native digits",
            count,
            Matchers.equalTo(calls)
        );
    }
}
