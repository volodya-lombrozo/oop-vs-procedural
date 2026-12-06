package filter;

import filter.app.AppGitHub;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class ProfiledProgramTest {

    @Test
    void listsTitlesOfItsLibraries() {
        MatcherAssert.assertThat(
            "does not list the titles of the libraries analyzed in the program",
            new ProfiledProgram(
                "teal-ľynx",
                "Ẃritten by hand",
                new Framework(
                    "Fŏo 4.0.17",
                    "teal/method-list-cpu.csv",
                    new AppGitHub("https://example.com/foo.git", "v4.0.17"),
                    "org.fŏo"
                ),
                new Framework(
                    "Bär 0.3.2",
                    "teal/method-list-cpu.csv",
                    new AppGitHub("https://example.com/bar.git", "0.3.2"),
                    "org.bär"
                )
            ).libraries(),
            Matchers.contains("Fŏo 4.0.17", "Bär 0.3.2")
        );
    }
}
