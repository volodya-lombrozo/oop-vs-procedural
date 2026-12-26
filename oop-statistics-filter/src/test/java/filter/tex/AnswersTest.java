package filter.tex;

import java.io.StringReader;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class AnswersTest {

    @Test
    void countsLibrariesThatFloorKeeps() {
        MatcherAssert.assertThat(
            "does not count only the libraries that the floor keeps",
            new Answers(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nÅ 1,80,0\nB 2,10,0\nĆ 3,20,0\n")),
                new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nÅ 1,7,10,5,0,0,0\nB 2,90,60,30,0,0,0\nĆ 3,400,213,2,0,0,0\n")),
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nÅ 1,9,1\nB 2,35,1\nĆ 3,25,2\n")),
                new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nÅ 1,12.6\nB 2,3\nĆ 3,7.2\n"))
            ).under(60L).get("libraries"),
            Matchers.equalTo("2")
        );
    }

    @Test
    void findsLargestMegamorphicShareAmongKeptLibraries() {
        MatcherAssert.assertThat(
            "does not leave the megamorphic share of a library below the floor out of the largest one",
            new Answers(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nŻ 4,3,0\nŹ 5,44,0\nŚ 6,17,0\n")),
                new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nŻ 4,31,29,0,0,0,0\nŹ 5,8,77,61,0,0,0\nŚ 6,2,78,9,0,0,0\n")),
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nŻ 4,6,0\nŹ 5,50,3\nŚ 6,11,9\n")),
                new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nŻ 4,13.9\nŹ 5,0.4\nŚ 6,8.1\n"))
            ).under(30L).get("megamorphic"),
            Matchers.equalTo("8.1")
        );
    }

    @Test
    void keepsEveryLibraryUnderNoFloor() {
        MatcherAssert.assertThat(
            "does not count the libraries with a static majority among all libraries when the floor is zero",
            new Answers(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nŒ 2,77,0\nÐ 8,51,0\nĦ 9,4,0\n")),
                new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nŒ 2,5,8,55,0,0,0\nÐ 8,6,1,99,0,0,0\nĦ 9,7,1450,3,0,0,0\n")),
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nŒ 2,14,1\nÐ 8,54,2\nĦ 9,6,3\n")),
                new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nŒ 2,0\nÐ 8,0\nĦ 9,1.4\n"))
            ).under(0L).get("majority"),
            Matchers.equalTo("2")
        );
    }

    @Test
    void countsKeptLibrariesWhereStaticMethodsRunMoreThanDeclared() {
        MatcherAssert.assertThat(
            "does not compare the executed and the declared shares of the kept libraries only",
            new Answers(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nĶ 1,2,0\nĻ 2,10,0\nŅ 3,20,0\n")),
                new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nĶ 1,7,10,5,0,0,0\nĻ 2,90,60,30,0,0,0\nŅ 3,400,213,2,0,0,0\n")),
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nĶ 1,9,1\nĻ 2,35,1\nŅ 3,25,2\n")),
                new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nĶ 1,1\nĻ 2,3\nŅ 3,7\n"))
            ).under(11L).get("busier"),
            Matchers.equalTo("1")
        );
    }

    @Test
    void findsLargestExecutedStaticShareAmongKeptLibraries() {
        MatcherAssert.assertThat(
            "does not leave the executed static share of a library below the floor out of the largest one",
            new Answers(
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Instance Private Methods, %\"\nĜ 1,47.5,0\nĤ 2,6,0\nĴ 3,9,0\n")),
                new Libraries(() -> new StringReader("Application,Total,Distinct Methods,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nĜ 1,640,27,100,0,0,0\nĤ 2,5,151,32.84,0,0,0\nĴ 3,9,399,11,0,0,0\n")),
                new Libraries(() -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nĜ 1,53,1\nĤ 2,8,1\nĴ 3,12,2\n")),
                new Libraries(() -> new StringReader("Application,\"Megamorphic Calls, %\"\nĜ 1,0\nĤ 2,3\nĴ 3,8\n"))
            ).under(28L).get("top"),
            Matchers.equalTo("32.8")
        );
    }
}
