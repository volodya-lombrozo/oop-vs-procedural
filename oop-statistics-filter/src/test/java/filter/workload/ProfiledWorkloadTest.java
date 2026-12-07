package filter.workload;

import java.io.StringReader;
import java.nio.file.Path;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class ProfiledWorkloadTest {

    @Test
    void sumsCallsOfAllHandlers(@TempDir final Path dir) {
        final int first = new Random().nextInt(9000) + 1;
        final int second = new Random().nextInt(9000) + 1;
        MatcherAssert.assertThat(
            "does not sum the calls of every method that handles a request",
            new ProfiledWorkload(
                "teal-ёж",
                new Plan(dir.resolve("absent.jmx")),
                new Profile(
                    () -> new StringReader(
                        String.format(
                            "class,method,descriptor,calls\nd.Ins,open,()V,%d\nd.Conn,parseOPNQRY,()V,%d\nd.Conn,parseCNTQRY,()V,777\n",
                            first,
                            second
                        )
                    )
                ),
                "d.Ins.open()V",
                "d.Conn.parseOPNQRY()V"
            ).served(),
            Matchers.equalTo((long) first + second)
        );
    }
}
