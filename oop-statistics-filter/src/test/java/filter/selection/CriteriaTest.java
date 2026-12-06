package filter.selection;

import java.io.IOException;
import java.io.StringReader;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class CriteriaTest {

    @Test
    void failsFewForks() throws IOException {
        MatcherAssert.assertThat(
            "does not fail a framework with too few forks",
            new Criteria(300, 150, 20_000, 5).fails(
                "forks",
                this.record("Đerby,379,143,352660,2011-06-19,true,2026-12-06,2023-02-26,2023-05-03")
            ),
            Matchers.is(true)
        );
    }

    @Test
    void failsYoungRepository() throws IOException {
        MatcherAssert.assertThat(
            "does not fail a repository younger than the years on the pinned day",
            new Criteria(300, 150, 20_000, 5).fails(
                "age",
                this.record("Ṁicronaut,6436,1250,137464,2019-01-20,true,2026-12-06,2023-02-26,2023-05-03")
            ),
            Matchers.is(true)
        );
    }

    @Test
    void passesOldRepository() throws IOException {
        MatcherAssert.assertThat(
            "fails a repository older than the years on the pinned day",
            new Criteria(300, 150, 20_000, 5).fails(
                "age",
                this.record("Ṽert.x,14685,2136,61031,2011-06-17,true,2026-12-06,2023-02-26,2023-05-03")
            ),
            Matchers.is(false)
        );
    }

    @Test
    void failsUnlistedFramework() throws IOException {
        MatcherAssert.assertThat(
            "does not fail a framework that the list does not hold",
            new Criteria(300, 150, 20_000, 5).fails(
                "listed",
                this.record("Ŝtruts,1372,889,111359,2014-01-15,false,2026-12-06,2023-02-26,2023-05-03")
            ),
            Matchers.is(true)
        );
    }

    @Test
    void rejectsUnknownCriterion() throws IOException {
        final CSVRecord record = this.record("Ĥ2,4647,1360,160545,2015-04-10,true,2026-12-06,2023-02-26,2023-05-03");
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new Criteria(300, 150, 20_000, 5).fails("ŵeight", record),
            "does not reject a criterion that it does not know"
        );
    }

    private CSVRecord record(final String row) throws IOException {
        return CSVFormat.RFC4180.withFirstRecordAsHeader().parse(
            new StringReader(String.format("Framework,Stars,Forks,Lines,Created,Listed,Fetched,Pinned,Profiled%n%s%n", row))
        ).getRecords().get(0);
    }
}
