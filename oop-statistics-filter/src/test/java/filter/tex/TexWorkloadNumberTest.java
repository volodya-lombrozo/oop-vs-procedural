package filter.tex;

import filter.workload.FakeWorkload;
import java.util.Arrays;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class TexWorkloadNumberTest {

    @Test
    void countsPrograms() {
        MatcherAssert.assertThat(
            "does not count the profiled programs",
            new TexWorkloadNumber(
                Arrays.asList(
                    new FakeWorkload("a", "x", 1, 2, 3, 4),
                    new FakeWorkload("b", "y", 1, 2, 3, 4),
                    new FakeWorkload("c", "z", 1, 2, 3, 4)
                ),
                "programs"
            ).text(),
            Matchers.equalTo("3%\n")
        );
    }

    @Test
    void countsSingleThreadPlans() {
        MatcherAssert.assertThat(
            "does not count the plans that send requests from one thread",
            new TexWorkloadNumber(
                Arrays.asList(
                    new FakeWorkload("a", "x", 1, 20, 3, 4),
                    new FakeWorkload("b", "y", 6, 20, 3, 4),
                    new FakeWorkload("c", "z", 1, 50, 3, 4)
                ),
                "single"
            ).text(),
            Matchers.equalTo("2%\n")
        );
    }

    @Test
    void printsFewestRequestsServed() {
        MatcherAssert.assertThat(
            "does not print the fewest requests that a program served",
            new TexWorkloadNumber(
                Arrays.asList(
                    new FakeWorkload("a", "x", 1, 2, 3, 913),
                    new FakeWorkload("b", "y", 1, 2, 3, 57),
                    new FakeWorkload("c", "z", 1, 2, 3, 1618)
                ),
                "served-min"
            ).text(),
            Matchers.equalTo("57%\n")
        );
    }

    @Test
    void printsMostMethodsInProfile() {
        MatcherAssert.assertThat(
            "does not print the most methods that one profile lists",
            new TexWorkloadNumber(
                Arrays.asList(
                    new FakeWorkload("a", "x", 1, 2, 4731, 9),
                    new FakeWorkload("b", "y", 1, 2, 807, 9)
                ),
                "methods-max"
            ).text(),
            Matchers.equalTo("4731%\n")
        );
    }

    @Test
    void rejectsUnknownNumber() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new TexWorkloadNumber(
                Arrays.asList(new FakeWorkload("a", "x", 1, 2, 3, 4)),
                "served-медиана"
            ).text(),
            "does not reject a number that the workloads cannot give"
        );
    }
}
