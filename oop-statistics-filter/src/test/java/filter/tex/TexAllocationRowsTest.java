package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexAllocationRowsTest {

    @Test
    void printsRowOfProgram() {
        MatcherAssert.assertThat(
            "does not print the requests, the bytes, the range of removed bytes, and the allocations of a program in one row",
            new TexAllocationRows(
                new Libraries(
                    () -> new StringReader(
                        "Application,Requests On,Requests Off,Bytes On,Bytes Off,\"Removed Bytes, %\",\"Least Removed Bytes, %\",\"Most Removed Bytes, %\",Allocations per Request\nazure-deer,987,1001,40960,51200,20.04,-1.26,33.333,733\n"
                    )
                )
            ).text(),
            Matchers.equalTo(
                "\\newcommand{\\allocationRows}{%\nazure-deer & 987 & 40960 & 1001 & 51200 & 20.0 & -1.3 & 33.3 & 733 \\\\\n}\n"
            )
        );
    }
}
