package filter.tex;

import filter.selection.Criteria;
import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class TexSelectionNumberTest {

    @Test
    void namesFrameworksThatFailCriterion() {
        MatcherAssert.assertThat(
            "does not name every framework that the list does not hold",
            new TexSelectionNumber(
                () -> new StringReader(
                    "Framework,Stars,Forks,Lines,Created,Listed,Fetched,Pinned,Profiled\nÄ,400,200,30000,2001-01-01,false,2026-12-06,2023-02-26,2023-05-03\nÖ,400,200,30000,2001-01-01,true,2026-12-06,2023-02-26,2023-05-03\nÜ,400,200,30000,2001-01-01,false,2026-12-06,2023-02-26,2023-05-03\nẞ,400,200,30000,2001-01-01,false,2026-12-06,2023-02-26,2023-05-03\n"
                ),
                new Criteria(300, 150, 20_000, 5),
                "fails-listed"
            ).text(),
            Matchers.equalTo("Ä, Ü and ẞ%\n")
        );
    }

    @Test
    void printsPinnedDay() {
        MatcherAssert.assertThat(
            "does not print the day of the pinned list",
            new TexSelectionNumber(
                () -> new StringReader(
                    "Framework,Stars,Forks,Lines,Created,Listed,Fetched,Pinned,Profiled\nŻ,400,200,30000,2001-01-01,true,2026-12-06,2023-02-26,2023-05-03\n"
                ),
                new Criteria(300, 150, 20_000, 5),
                "pinned"
            ).text(),
            Matchers.equalTo("26 February 2023%\n")
        );
    }

    @Test
    void rejectsUnknownName() {
        final TexSelectionNumber number = new TexSelectionNumber(
            () -> new StringReader(
                "Framework,Stars,Forks,Lines,Created,Listed,Fetched,Pinned,Profiled\nŻ,400,200,30000,2001-01-01,true,2026-12-06,2023-02-26,2023-05-03\n"
            ),
            new Criteria(300, 150, 20_000, 5),
            "ŵho"
        );
        Assertions.assertThrows(
            IllegalArgumentException.class,
            number::text,
            "does not reject a fact that it does not know"
        );
    }
}
