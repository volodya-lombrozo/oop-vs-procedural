package filter.claim;

import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class LightTest {

    @Test
    void namesItsKind() {
        MatcherAssert.assertThat(
            "does not turn a library into a part that the study leaves out as light",
            new Light(new FakeClaim("library", "ŵren", "ŷ.")).kind(),
            Matchers.equalTo("light")
        );
    }

    @Test
    void staysInProfileOfLibrary() {
        MatcherAssert.assertThat(
            "does not stay in the profile of the library that it leaves out",
            new Light(new FakeClaim("library", "ĝull-7", "ĥ.")).profile(),
            Matchers.equalTo("ĝull-7")
        );
    }

    @Test
    void coversMethodsOfLibrary() {
        MatcherAssert.assertThat(
            "does not cover a method of the library that it leaves out",
            new Light(new FakeClaim("library", "ĉrow", "ĵay.")).covers("ĵay.Nest.lay()V"),
            Matchers.is(true)
        );
    }
}
