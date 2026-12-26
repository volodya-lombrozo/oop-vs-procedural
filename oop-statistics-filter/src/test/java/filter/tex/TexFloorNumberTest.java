package filter.tex;

import java.io.StringReader;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class TexFloorNumberTest {

    @Test
    void printsMethodsThatFloorDemands() {
        final long methods = ThreadLocalRandom.current().nextLong(11, 200);
        MatcherAssert.assertThat(
            "does not print the number of methods that the floor demands",
            new TexFloorNumber(
                new Floor(
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nÅ 1,7,10,5,0,0,0\nĆ 3,400,213,2,0,0,0\n")),
                    methods
                ),
                new Answers(
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nÅ 1,80\nĆ 3,20\n")),
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nÅ 1,7,10,5,0,0,0\nĆ 3,400,213,2,0,0,0\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nÅ 1,9,1\nĆ 3,25,2\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nÅ 1,12.6\nĆ 3,7.2\n"))
                ),
                "floor-methods"
            ).text(),
            Matchers.equalTo(String.format("%d%%\n", methods))
        );
    }

    @Test
    void countsLibrariesBelowFloor() {
        MatcherAssert.assertThat(
            "does not count the libraries that the floor drops",
            new TexFloorNumber(
                new Floor(
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nŻ 4,31,29,0,0,0,0\nŹ 5,8,77,61,0,0,0\nŚ 6,2,28,9,0,0,0\n")),
                    30L
                ),
                new Answers(
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nŻ 4,3\nŹ 5,44\nŚ 6,17\n")),
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nŻ 4,31,29,0,0,0,0\nŹ 5,8,77,61,0,0,0\nŚ 6,2,28,9,0,0,0\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nŻ 4,6,0\nŹ 5,50,3\nŚ 6,11,9\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nŻ 4,13.9\nŹ 5,0.4\nŚ 6,8.1\n"))
                ),
                "floor-dropped"
            ).text(),
            Matchers.equalTo("2%\n")
        );
    }

    @Test
    void findsFewestMethodsOfKeptLibrary() {
        MatcherAssert.assertThat(
            "does not print the fewest methods that a kept library entered",
            new TexFloorNumber(
                new Floor(
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nĶ 1,7,10,5,0,0,0\nĻ 2,90,63,30,0,0,0\nŅ 3,400,213,2,0,0,0\n")),
                    11L
                ),
                new Answers(
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\"\nĶ 1,2\nĻ 2,10\nŅ 3,20\n")),
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nĶ 1,7,10,5,0,0,0\nĻ 2,90,63,30,0,0,0\nŅ 3,400,213,2,0,0,0\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nĶ 1,9,1\nĻ 2,35,1\nŅ 3,25,2\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nĶ 1,1\nĻ 2,3\nŅ 3,7\n"))
                ),
                "floor-fewest"
            ).text(),
            Matchers.equalTo("63%\n")
        );
    }

    @Test
    void printsAnswerUnderOtherFloor() {
        MatcherAssert.assertThat(
            "does not print an answer as it would be under the floor that the name gives",
            new TexFloorNumber(
                new Floor(
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nŻ 4,31,29,0,0,0,0\nŹ 5,8,77,61,0,0,0\nŚ 6,2,78,9,0,0,0\n")),
                    30L
                ),
                new Answers(
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nŻ 4,3,0\nŹ 5,44,0\nŚ 6,17,0\n")),
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nŻ 4,31,29,0,0,0,0\nŹ 5,8,77,61,0,0,0\nŚ 6,2,78,9,0,0,0\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nŻ 4,6,0\nŹ 5,50,3\nŚ 6,11,9\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nŻ 4,13.9\nŹ 5,0.4\nŚ 6,8.1\n"))
                ),
                "floor-0-megamorphic"
            ).text(),
            Matchers.equalTo("13.9%\n")
        );
    }

    @Test
    void refusesUnknownName() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new TexFloorNumber(
                new Floor(
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nŒ 2,5,8,55,0,0,0\nĦ 9,7,1450,3,0,0,0\n")),
                    5L
                ),
                new Answers(
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nŒ 2,77,0\nĦ 9,4,0\n")),
                    new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nŒ 2,5,8,55,0,0,0\nĦ 9,7,1450,3,0,0,0\n")),
                    new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nŒ 2,14,1\nĦ 9,6,3\n")),
                    new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nŒ 2,0\nĦ 9,1.4\n"))
                ),
                "floor-0-weather"
            ).text(),
            "does not refuse the name of an answer that it does not know"
        );
    }
}
