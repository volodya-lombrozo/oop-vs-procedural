package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexAllocationRowsTest {

    @Test
    void printsRowOfProgram() {
        MatcherAssert.assertThat(
            "does not print the requests, the bytes, and the allocations of a program in one row",
            new TexAllocationRows(
                new Libraries(
                    () -> new StringReader(
                        "Application,Requests On,Requests Off,Bytes On,Bytes Off,\"Removed Bytes, %\",Allocations per Request\nazure-deer,987,1001,40960,51200,20.04,733\n"
                    )
                )
            ).text(),
            Matchers.equalTo(
                "\\newcommand{\\allocationRows}{%\nazure-deer & 987 & 40960 & 1001 & 51200 & 20.0 & 733 \\\\\n}\n"
            )
        );
    }
}
