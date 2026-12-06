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
                            "\"Method\",\"Count\"\n\"d.Ins.open() Ins.java\",\"%d\"\n\"d.Conn.parseOPNQRY() Conn.java\",\"%d\"\n\"d.Conn.parseCNTQRY() Conn.java\",\"777\"\n",
                            first,
                            second
                        )
                    )
                ),
                "d.Ins.open()",
                "d.Conn.parseOPNQRY()"
            ).served(),
            Matchers.equalTo((long) first + second)
        );
    }
}
