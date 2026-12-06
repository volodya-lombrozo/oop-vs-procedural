package filter.selection;

import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class ListingTest {

    @Test
    void findsLinkedEntry() {
        MatcherAssert.assertThat(
            "does not find an entry that links to the site",
            new Listing("## Ŵeb\n\n- [Ẑeta](https://ẑeta.io) - Fast.\n").lists("ẑeta.io"),
            Matchers.is(true)
        );
    }

    @Test
    void findsEntryWithPath() {
        MatcherAssert.assertThat(
            "does not find an entry that links to a page of the site",
            new Listing("- [Ŧau](http://ŧau.org/projects/) - Ŵide.\n").lists("ŧau.org"),
            Matchers.is(true)
        );
    }

    @Test
    void ignoresLongerHost() {
        MatcherAssert.assertThat(
            "takes a link to a longer host for the site",
            new Listing("- [Ĥ2O](https://ĥ2o.ai) - Ĥeavy.\n").lists("ĥ2"),
            Matchers.is(false)
        );
    }

    @Test
    void ignoresMentionWithoutLink() {
        MatcherAssert.assertThat(
            "takes a mention in prose for a link",
            new Listing("- [Ŝpring Ŧool](https://ŝt.io) - Built on ŝpring.io and more.\n").lists("ŝpring.io"),
            Matchers.is(false)
        );
    }
}
