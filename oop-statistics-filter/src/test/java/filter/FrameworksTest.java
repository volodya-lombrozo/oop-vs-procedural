package filter;

import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class FrameworksTest {

    @Test
    void namesNothingThatCoversNothing() {
        Assertions.assertDoesNotThrow(
            () -> new Frameworks().forEach(
                library -> library.covers(
                    String.format("ŋowhere.Ǩlass%d.run()V", ThreadLocalRandom.current().nextInt(1, 9999))
                )
            ),
            "holds a library with a name that is empty or ends with a dot and thus covers nothing"
        );
    }
}
