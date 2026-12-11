package filter.selection;

import java.io.StringReader;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class SnapshotTest {

    @Test
    void findsRowOfRepository() {
        final long stars = new Random().nextInt(90_000);
        MatcherAssert.assertThat(
            "does not find the row of the repository among the others",
            new Snapshot(
                () -> new StringReader(
                    String.format(
                        "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,7,3,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\nŷ/ö,%d,11,2012-03-04,2026-11-30,ƈ0ffee,2023-02-26\n",
                        stars
                    )
                )
            ).row("ŷ/ö").get("Stars"),
            Matchers.equalTo(String.valueOf(stars))
        );
    }

    @Test
    void skipsRepositoryWithLongerName() {
        final long forks = new Random().nextInt(40_000);
        MatcherAssert.assertThat(
            "takes the row of a repository with a longer name for the row of the repository",
            new Snapshot(
                () -> new StringReader(
                    String.format(
                        "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä-site,7,3,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\nŵ/ä,9,%d,2012-03-04,2026-11-30,ƈ0ffee,2023-02-26\n",
                        forks
                    )
                )
            ).row("ŵ/ä").get("Forks"),
            Matchers.equalTo(String.valueOf(forks))
        );
    }

    @Test
    void rejectsRepositoryThatItDoesNotHold() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader(
                "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,7,3,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\n"
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> snapshot.row("ŵ/ü"),
            "does not reject a repository that it does not hold"
        );
    }

    @Test
    void namesCommitOfList() {
        final String commit = String.format("ƈ%x", new Random().nextInt(1_000_000));
        MatcherAssert.assertThat(
            "does not name the commit of the list that its rows share",
            new Snapshot(
                () -> new StringReader(
                    String.format(
                        "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,7,3,2009-05-21,2026-11-30,%s,2023-02-26\nŷ/ö,9,11,2012-03-04,2026-11-30,%1$s,2023-02-26\n",
                        commit
                    )
                )
            ).commit(),
            Matchers.equalTo(commit)
        );
    }

    @Test
    void rejectsRowsWithDifferentCommits() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader(
                "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,7,3,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\nŷ/ö,9,11,2012-03-04,2026-11-30,ɗecaf,2023-02-26\n"
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            snapshot::commit,
            "does not reject rows that name different commits of the list"
        );
    }

    @Test
    void rejectsSnapshotWithoutRows() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader("Repository,Stars,Forks,Created,Fetched,Commit,Pinned\n")
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            snapshot::commit,
            "does not reject a snapshot that holds no rows"
        );
    }

    @Test
    void rejectsRowsWithDifferentFetchedDays() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader(
                "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,7,3,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\nŷ/ö,9,11,2012-03-04,2026-11-02,ƈ0ffee,2023-02-26\n"
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> snapshot.row("ŵ/ä"),
            "does not reject rows that were fetched on different days"
        );
    }

    @Test
    void rejectsRowsWithDifferentPinnedDays() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader(
                "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,7,3,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\nŷ/ö,9,11,2012-03-04,2026-11-30,ƈ0ffee,2022-01-01\n"
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> snapshot.row("ŵ/ä"),
            "does not reject rows that give different days to one commit of the list"
        );
    }

    @Test
    void rejectsTwoRowsOfOneRepository() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader(
                "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,11111,3,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\nŵ/ä,99,3,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\n"
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> snapshot.row("ŵ/ä"),
            "does not reject two rows of one repository"
        );
    }

    @Test
    void rejectsBlankLine() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader(
                "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,7,3,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\n\n"
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> snapshot.row("ŵ/ä"),
            "does not reject a blank line after the rows"
        );
    }

    @Test
    void rejectsEmptyStars() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader(
                "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,,3,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\n"
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> snapshot.row("ŵ/ä"),
            "does not reject a repository without stars"
        );
    }

    @Test
    void rejectsNegativeStars() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader(
                "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,-7,3,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\n"
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> snapshot.row("ŵ/ä"),
            "does not reject a negative number of stars"
        );
    }

    @Test
    void rejectsForksThatAreNotNumber() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader(
                "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,7,ŧhree,2009-05-21,2026-11-30,ƈ0ffee,2023-02-26\n"
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> snapshot.row("ŵ/ä"),
            "does not reject forks that are not a number"
        );
    }

    @Test
    void rejectsMalformedCreationDay() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader(
                "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,7,3,21 May 2009,2026-11-30,ƈ0ffee,2023-02-26\n"
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> snapshot.row("ŵ/ä"),
            "does not reject a creation day that is not a day"
        );
    }

    @Test
    void rejectsImpossibleFetchedDay() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader(
                "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,7,3,2009-05-21,2026-11-31,ƈ0ffee,2023-02-26\n"
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> snapshot.row("ŵ/ä"),
            "does not reject a fetched day that the calendar does not have"
        );
    }

    @Test
    void rejectsMalformedPinnedDay() {
        final Snapshot snapshot = new Snapshot(
            () -> new StringReader(
                "Repository,Stars,Forks,Created,Fetched,Commit,Pinned\nŵ/ä,7,3,2009-05-21,2026-11-30,ƈ0ffee,ýesterday\n"
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> snapshot.row("ŵ/ä"),
            "does not reject a pinned day that is not a day"
        );
    }
}
