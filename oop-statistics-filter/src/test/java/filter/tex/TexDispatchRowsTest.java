package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexDispatchRowsTest {

    @Test
    void printsRowOfLibrary() {
        MatcherAssert.assertThat(
            "does not print the shares of calls and the allocations of a library in one row",
            new TexDispatchRows(
                new Libraries(
                    () -> new StringReader(
                        "Application,Calls,\"Static Calls, %\",\"Special Calls, %\",\"Dispatched Calls, %\",\"One Receiver, %\",\"Two Receivers, %\",\"More Receivers, %\",\"One Target, %\",\"Megamorphic Calls, %\",Allocations per Request\nJetty 11.0.15,9000,10.04,20,69.96,90.01,5,4.99,95.55,1.25,317\n"
                    )
                )
            ).text(),
            Matchers.equalTo(
                "\\newcommand{\\dispatchRows}{%\nJetty 11.0.15 & 10.0 & 20.0 & 70.0 & 90.0 & 5.0 & 5.0 & 95.6 & 1.3 & 317 \\\\\n}\n"
            )
        );
    }
}
