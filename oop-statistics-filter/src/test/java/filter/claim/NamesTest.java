package filter.claim;

import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class NamesTest {

    @Test
    void coversMethodOfNamedClass() {
        MatcherAssert.assertThat(
            "does not cover a method of a class that it names in full",
            new Names("ŏrg.hib.dialect", "ŏrg.hib.Çache").covers("ŏrg.hib.Çache.evict(I)V"),
            Matchers.is(true)
        );
    }

    @Test
    void coversNamedClassItself() {
        MatcherAssert.assertThat(
            "does not cover a class that it names in full",
            new Names("ŏrg.hib.Çache").covers("ŏrg.hib.Çache"),
            Matchers.is(true)
        );
    }

    @Test
    void coversMethodOfClassNestedInNamedClass() {
        MatcherAssert.assertThat(
            "does not cover a method of a class nested in a class that it names",
            new Names("ŏrg.hib.Çache").covers(
                String.format("ŏrg.hib.Çache$Slot%d.<init>()V", ThreadLocalRandom.current().nextInt(1, 99))
            ),
            Matchers.is(true)
        );
    }

    @Test
    void coversClassOfSubpackage() {
        MatcherAssert.assertThat(
            "does not cover a class in a subpackage of a package that it names",
            new Names("żu.ķel").covers("żu.ķel.internal.Ťap"),
            Matchers.is(true)
        );
    }

    @Test
    void skipsClassThatOnlyStartsWithNamedClass() {
        MatcherAssert.assertThat(
            "covers a class whose name only starts with the name of a class that it names",
            new Names("ŏrg.hib.Çache").covers("ŏrg.hib.ÇacheMode.valueOf(Ljava/lang/String;)V"),
            Matchers.is(false)
        );
    }

    @Test
    void skipsPackageThatOnlyStartsWithNamedPackage() {
        MatcherAssert.assertThat(
            "covers a package whose name only starts with the name of a package that it names",
            new Names("żu.ķel").covers("żu.ķelvin.Ťap.open()V"),
            Matchers.is(false)
        );
    }

    @Test
    void skipsSiblingOfNamedClass() {
        MatcherAssert.assertThat(
            "covers a class that shares only its package with a class that it names",
            new Names("ŏrg.hib.Çache").covers("ŏrg.hib.Šession.close()V"),
            Matchers.is(false)
        );
    }

    @Test
    void rejectsNameThatEndsWithDot() {
        final Names names = new Names("żu.ķel", "kåfka.");
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> names.covers("żu.ķel.Ťap.open()V"),
            "does not reject a name that ends with a dot and thus covers nothing"
        );
    }

    @Test
    void rejectsEmptyName() {
        final Names names = new Names("ŏrg.hib.Çache", "");
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> names.covers("ŏrg.hib.Çache.evict(I)V"),
            "does not reject an empty name, which covers nothing"
        );
    }
}
