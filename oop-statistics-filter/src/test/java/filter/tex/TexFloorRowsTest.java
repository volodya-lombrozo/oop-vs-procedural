package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TexFloorRowsTest {

    @Test
    void printsAnswersUnderEachFloor() {
        MatcherAssert.assertThat(
            "does not print the floor, the libraries that it keeps, and their numbers in one row",
            new TexFloorRows(
                new Answers(
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nÅ 1,80,0\nB 2,10,0\nĆ 3,20,0\n")),
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\"\nÅ 1,7,10,5\nB 2,90,60,30\nĆ 3,400,213,2\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nÅ 1,9,1\nB 2,35,1\nĆ 3,25,2\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nÅ 1,12.6\nB 2,3\nĆ 3,7.2\n"))
                ),
                0L,
                47L
            ).text(),
            Matchers.containsString("47 & 2 & 15.0 & 0 & 16.0 & 30.0 & 1 & 1 & ")
        );
    }

    @Test
    void endsRowWithLargestMegamorphicShare() {
        MatcherAssert.assertThat(
            "does not end the row of a floor with the largest megamorphic share that it leaves",
            new TexFloorRows(
                new Answers(
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nŻ 4,3,0\nŹ 5,44,0\nŚ 6,17,0\n")),
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\"\nŻ 4,31,29,0\nŹ 5,8,77,61\nŚ 6,2,78,9\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nŻ 4,6,0\nŹ 5,50,3\nŚ 6,11,9\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nŻ 4,13.9\nŹ 5,0.4\nŚ 6,8.1\n"))
                ),
                30L
            ).text(),
            Matchers.containsString(" & 8.1 \\\\")
        );
    }

    @Test
    void wrapsRowsIntoMacro() {
        MatcherAssert.assertThat(
            "does not wrap the rows into the floor macro",
            new TexFloorRows(
                new Answers(
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nŒ 2,77,0\nĦ 9,4,0\n")),
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\"\nŒ 2,5,8,55\nĦ 9,7,1450,3\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nŒ 2,14,1\nĦ 9,6,3\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nŒ 2,0\nĦ 9,1.4\n"))
                ),
                0L
            ).text(),
            Matchers.startsWith("\\newcommand{\\floorRows}{%\n")
        );
    }
}
