package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class TexShareNumberTest {

    @Test
    void printsMeanShareOfColumn() {
        MatcherAssert.assertThat(
            "does not print the mean share of a column across the rows",
            new TexShareNumber(
                new Libraries(() -> new StringReader("Application,\"One Receiver, %\",\"One Target, %\"\nA 1,80.25,3\nB 2,60,4\n")),
                "dispatch",
                "dispatch-one-receiver-mean"
            ).text(),
            Matchers.equalTo("70.1%\n")
        );
    }

    @Test
    void printsLargestShareOfColumn() {
        MatcherAssert.assertThat(
            "does not print the largest share of a column across the rows",
            new TexShareNumber(
                new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nA 1,1.25\nB 2,7.75\nC 3,0\n")),
                "dispatch",
                "dispatch-megamorphic-calls-max"
            ).text(),
            Matchers.equalTo("7.8%\n")
        );
    }

    @Test
    void printsSecondLargestShareOfColumn() {
        MatcherAssert.assertThat(
            "does not print the second largest share of a column across the rows",
            new TexShareNumber(
                new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nÆ 3,2.5\nØ 7,12.34\nÅ 9,8.06\nÞ 1,0\n")),
                "dispatch",
                "dispatch-megamorphic-calls-runner-up"
            ).text(),
            Matchers.equalTo("8.1%\n")
        );
    }

    @Test
    void printsNameOfRowWithLargestShare() {
        MatcherAssert.assertThat(
            "does not print the name of the row with the largest share of a column",
            new TexShareNumber(
                new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nÆ 3,2.5\nØre 7.1,12.34\nÅ 9,8.06\n")),
                "dispatch",
                "dispatch-megamorphic-calls-max-name"
            ).text(),
            Matchers.equalTo("Øre 7.1%\n")
        );
    }

    @Test
    void printsWidestSpreadOfColumnOverRunsOfRow() {
        MatcherAssert.assertThat(
            "does not print the widest spread of a column over the runs of a row",
            new TexShareNumber(
                new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nÄ 1,1.25\nÄ 1,1.5\nБ 2,7.75\nБ 2,6.87\nБ 2,7.1\n")),
                "dispatch",
                "dispatch-megamorphic-calls-spread"
            ).text(),
            Matchers.equalTo("0.9%\n")
        );
    }

    @Test
    void refusesSpreadOfRowThatRanOnce() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new TexShareNumber(
                new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nÄ 1,1.25\nÄ 1,1.5\nБ 2,7.75\n")),
                "dispatch",
                "dispatch-megamorphic-calls-spread"
            ).text(),
            "does not refuse to print a spread while a row ran only once"
        );
    }

    @Test
    void countsRowsWhoseShareIsPrintedAboveZero() {
        MatcherAssert.assertThat(
            "does not count only the rows whose share, as the paper prints it, lies above zero",
            new TexShareNumber(
                new Libraries(() -> new StringReader("Application,\"Least Removed Bytes, %\"\nazure-ëel,-1.4\nplum-yak,0\nteal-fox,3.31\ngrey-emu,0.04\n")),
                "allocation",
                "allocation-least-removed-bytes-positive"
            ).text(),
            Matchers.equalTo("1%\n")
        );
    }

    @Test
    void printsSmallestShareOfColumn() {
        MatcherAssert.assertThat(
            "does not print the smallest share of a column across the rows",
            new TexShareNumber(
                new Libraries(() -> new StringReader("Application,\"Removed Bytes, %\"\nquiet-fox,41\nloud-owl,12.5\n")),
                "allocation",
                "allocation-removed-bytes-min"
            ).text(),
            Matchers.equalTo("12.5%\n")
        );
    }

    @Test
    void printsShareOfOneRow() {
        MatcherAssert.assertThat(
            "does not print the share of one row found by its name",
            new TexShareNumber(
                new Libraries(() -> new StringReader("Application,\"Dispatched Calls, %\"\nVert.X 4.4.4,55.55\nNetty 4.1.94.Final,9\n")),
                "dispatch",
                "dispatch-vert.x-4.4.4-dispatched-calls"
            ).text(),
            Matchers.equalTo("55.6%\n")
        );
    }

    @Test
    void rejectsUnknownName() {
        final TexShareNumber tex = new TexShareNumber(
            new Libraries(() -> new StringReader("Application,\"Static Calls, %\"\nЖ 1,5\n")),
            "dispatch",
            "dispatch-absent-mean"
        );
        Assertions.assertThrows(
            IllegalArgumentException.class,
            tex::text,
            "does not reject a name of no number"
        );
    }
}
