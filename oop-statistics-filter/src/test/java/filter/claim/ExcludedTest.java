package filter.claim;

import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class ExcludedTest {

    @Test
    void coversMethodOfItsPackage() {
        MatcherAssert.assertThat(
            "does not cover a method in one of its packages",
            new Excluded("ŝcala", "ķafka/p.csv", "ķafka.", "ŝcala.").covers("ŝcala.Option.get() Option.scala"),
            Matchers.is(true)
        );
    }

    @Test
    void ignoresMethodOfOtherPackage() {
        MatcherAssert.assertThat(
            "covers a method outside of its packages",
            new Excluded("jdk", "þ/q.csv", "java.").covers("javax.Ŵ.run() Ŵ.java"),
            Matchers.is(false)
        );
    }
}
