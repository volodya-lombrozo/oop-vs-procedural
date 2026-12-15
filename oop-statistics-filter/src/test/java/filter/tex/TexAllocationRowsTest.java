package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexAllocationRowsTest {

    @Test
    void printsRowOfProgram() {
        MatcherAssert.assertThat(
            "does not print the requests, the bytes, the ranges of removed bytes under both compilers, and the allocations of a program in one row",
            new TexAllocationRows(
                new Libraries(
                    () -> new StringReader(
                        "Application,Requests On,Requests Off,Bytes On,Bytes Off,\"Removed Bytes, %\",\"Least Removed Bytes, %\",\"Most Removed Bytes, %\",Graal Requests On,Graal Requests Off,Graal Bytes On,Graal Bytes Off,\"Graal Removed Bytes, %\",\"Graal Least Removed Bytes, %\",\"Graal Most Removed Bytes, %\",\"Graal Relative Bytes, %\",Allocations per Request\nazure-deer,987,1001,40960,51200,20.04,-1.26,33.333,1213,1307,39017,44444,12.21,-3.07,18.96,95.26,733\n"
                    )
                )
            ).text(),
            Matchers.equalTo(
                "\\newcommand{\\allocationRows}{%\nazure-deer & 987 & 40960 & 1001 & 51200 & 20.0 & -1.3 & 33.3 & 12.2 & -3.1 & 19.0 & 733 \\\\\n}\n"
            )
        );
    }
}
