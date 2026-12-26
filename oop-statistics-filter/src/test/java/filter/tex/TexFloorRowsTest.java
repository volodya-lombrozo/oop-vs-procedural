package filter.tex;

import java.io.StringReader;
import java.util.List;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class TexFloorRowsTest {

    @Test
    void printsAnswersUnderEachFloor() {
        MatcherAssert.assertThat(
            "does not print the floor, the libraries that it keeps, and their numbers in one row",
            new TexFloorRows(
                new Answers(
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nÅ 1,80,0\nB 2,10,0\nĆ 3,20,0\n")),
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nÅ 1,7,10,5,0,0,0\nB 2,90,60,30,0,0,0\nĆ 3,400,213,2,0,0,0\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nÅ 1,9,1\nB 2,35,1\nĆ 3,25,2\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nÅ 1,12.6\nB 2,3\nĆ 3,7.2\n"))
                ),
                List.of("libraries", "declared", "majority", "executed", "top", "busier", "quieter"),
                0L,
                47L
            ).text(),
            Matchers.containsString("47 & 2 & 15.0 & 0 & 16.0 & 30.0 & 1 & 1 \\\\")
        );
    }

    @Test
    void endsRowWithLargestMegamorphicShare() {
        MatcherAssert.assertThat(
            "does not end the row of a floor with the largest megamorphic share that it leaves",
            new TexFloorRows(
                new Answers(
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nŻ 4,3,0\nŹ 5,44,0\nŚ 6,17,0\n")),
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nŻ 4,31,29,0,0,0,0\nŹ 5,8,77,61,0,0,0\nŚ 6,2,78,9,0,0,0\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nŻ 4,6,0\nŹ 5,50,3\nŚ 6,11,9\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nŻ 4,13.9\nŹ 5,0.4\nŚ 6,8.1\n"))
                ),
                List.of("busy", "megamorphic"),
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
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nŒ 2,5,8,55,0,0,0\nĦ 9,7,1450,3,0,0,0\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nŒ 2,14,1\nĦ 9,6,3\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nŒ 2,0\nĦ 9,1.4\n"))
                ),
                List.of("probability", "cover"),
                0L
            ).text(),
            Matchers.startsWith("\\newcommand{\\floorRows}{%\n")
        );
    }

    @Test
    void printsOnlyColumnsAskedFor() {
        MatcherAssert.assertThat(
            "does not leave out the numbers that nobody asked for, or does not keep the order of those asked for",
            new TexFloorRows(
                new Answers(
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nǅ 7,61,0\nØ 3,8,0\n")),
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nǅ 7,19,93,4,0,0,0\nØ 3,6,211,13,0,0,0\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nǅ 7,23,2\nØ 3,5,1\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nǅ 7,2.3\nØ 3,5.9\n"))
                ),
                List.of("megamorphic", "libraries"),
                86L
            ).text(),
            Matchers.containsString("86 & 5.9 & 2 \\\\")
        );
    }

    @Test
    void refusesColumnThatAnswersDontKnow() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new TexFloorRows(
                new Answers(
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nÞ 8,36,0\nĲ 1,9,0\n")),
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nÞ 8,14,67,21,0,0,0\nĲ 1,3,305,6,0,0,0\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nÞ 8,18,4\nĲ 1,7,2\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nÞ 8,4.7\nĲ 1,0.9\n"))
                ),
                List.of("libraries", "tide"),
                53L
            ).text(),
            "does not refuse a column that the answers dont know"
        );
    }
}
