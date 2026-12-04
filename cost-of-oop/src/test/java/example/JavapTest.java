package example;

import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class JavapTest {

    @Test
    void disassemblesCompiledClass() {
        MatcherAssert.assertThat(
            "does not disassemble the static calls of the procedural program",
            new Javap(System.getProperty("java.class.path"), "example.Procedural").text(),
            Matchers.containsString("invokestatic")
        );
    }
}
