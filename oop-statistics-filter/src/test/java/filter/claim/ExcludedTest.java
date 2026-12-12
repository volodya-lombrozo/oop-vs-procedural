package filter.claim;

import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class ExcludedTest {

    @Test
    void coversMethodOfItsPackage() {
        MatcherAssert.assertThat(
            "does not cover a method in one of its packages",
            new Excluded("ŝcala", "ķafka/p.csv", "ķafka", "ŝcala").covers("ŝcala.Option.get() Option.scala"),
            Matchers.is(true)
        );
    }

    @Test
    void ignoresMethodOfPackageThatOnlyStartsWithItsName() {
        MatcherAssert.assertThat(
            "covers a method of a package whose name only starts with the name of one of its packages",
            new Excluded("cŏpy", "drŏpwizard/q.csv", "org.ĥ2").covers("org.ĥ2x.Ťool.run()V"),
            Matchers.is(false)
        );
    }
}
