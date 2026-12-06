package filter.tex;

import filter.claim.FakeClaim;
import java.io.StringReader;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class TexClaimNumberTest {

    @Test
    void sharesKindInProfile() {
        MatcherAssert.assertThat(
            "does not give the share of the profile calls that a kind claims",
            new TexClaimNumber(
                Arrays.asList(
                    new FakeClaim("library", "ŵolf/p.csv", "org.ŵ"),
                    new FakeClaim("jdk", "ŵolf/p.csv", "java.")
                ),
                name -> () -> new StringReader(
                    "\"Method\",\"Count\"\n\"java.lang.Ä.b() Ä.java\",\"30001\"\n\"org.ŵ.C.d() C.java\",\"60002\"\n\"org.ŵ.C.e() C.java\",\"9999\"\n"
                ),
                20_000,
                "jdk-ŵolf"
            ).text(),
            Matchers.equalTo("30.0%\n")
        );
    }

    @Test
    void countsCallsOfKind() {
        final int calls = new Random().nextInt(20_000) + 1;
        MatcherAssert.assertThat(
            "does not count the calls that a kind claims in a profile",
            new TexClaimNumber(
                Arrays.asList(new FakeClaim("dropped", "ĥ2/p.csv", "org.ĥ2")),
                name -> () -> new StringReader(
                    String.format(
                        "\"Method\",\"Count\"\n\"org.ĥ2.Ŝ.run() Ŝ.java\",\"%d\"\n\"java.util.Ŷ.get() Ŷ.java\",\"17\"\n",
                        calls
                    )
                ),
                20_000,
                "dropped-ĥ2-calls"
            ).text(),
            Matchers.equalTo(String.format(Locale.ROOT, "%,d%%\n", calls))
        );
    }

    @Test
    void countsProfileCalls() {
        MatcherAssert.assertThat(
            "does not count all calls of a profile",
            new TexClaimNumber(
                Arrays.asList(new FakeClaim("dropped", "ğnu/p.csv", "org.ğ")),
                name -> () -> new StringReader(
                    "\"Method\",\"Count\"\n\"org.ğ.Q.w() Q.java\",\"14\"\n\"java.util.E.r() E.java\",\"18377\"\n"
                ),
                20_000,
                "calls-ğnu"
            ).text(),
            Matchers.equalTo("18,391%\n")
        );
    }

    @Test
    void findsLargestShareAcrossProfiles() {
        MatcherAssert.assertThat(
            "does not find the largest share of a kind across profiles",
            new TexClaimNumber(
                Arrays.asList(
                    new FakeClaim("jdk", "à/p.csv", "java."),
                    new FakeClaim("jdk", "ö/p.csv", "java."),
                    new FakeClaim("library", "à/p.csv", "ç."),
                    new FakeClaim("library", "ö/p.csv", "ç.")
                ),
                name -> () -> new StringReader(
                    name.startsWith("à")
                        ? "\"Method\",\"Count\"\n\"java.a.B.c() B.java\",\"25000\"\n\"ç.D.e() D.java\",\"75000\"\n"
                        : "\"Method\",\"Count\"\n\"java.a.B.c() B.java\",\"62500\"\n\"ç.D.e() D.java\",\"37500\"\n"
                ),
                20_000,
                "jdk-max"
            ).text(),
            Matchers.equalTo("62.5%\n")
        );
    }

    @Test
    void findsSmallestLibrary() {
        MatcherAssert.assertThat(
            "does not find the calls of the smallest library",
            new TexClaimNumber(
                Arrays.asList(
                    new FakeClaim("library", "ẑ/p.csv", "ẑ.one"),
                    new FakeClaim("library", "ẑ/p.csv", "ẑ.two")
                ),
                name -> () -> new StringReader(
                    "\"Method\",\"Count\"\n\"ẑ.one.A.b() A.java\",\"20001\"\n\"ẑ.two.C.d() C.java\",\"93117\"\n"
                ),
                20_000,
                "smallest-library"
            ).text(),
            Matchers.equalTo("20,001%\n")
        );
    }

    @Test
    void findsLargestUnclaimedGroup() {
        MatcherAssert.assertThat(
            "does not find the largest group of calls that no claim covers",
            new TexClaimNumber(
                Arrays.asList(new FakeClaim("library", "ĵ/p.csv", "ĵ.")),
                name -> () -> new StringReader(
                    "\"Method\",\"Count\"\n\"ĵ.A.b() A.java\",\"40000\"\n\"org.ŷ.u.V.w() V.java\",\"700\"\n\"org.ŷ.u.X.y() X.java\",\"77\"\n\"org.ŷ.k.Z.z() Z.java\",\"9000\"\n"
                ),
                20_000,
                "residual-max"
            ).text(),
            Matchers.equalTo("9,000%\n")
        );
    }

    @Test
    void printsThreshold() {
        MatcherAssert.assertThat(
            "does not print the threshold of calls",
            new TexClaimNumber(
                Arrays.asList(new FakeClaim("library", "ũ/p.csv", "ũ.")),
                name -> () -> new StringReader("\"Method\",\"Count\"\n\"ũ.A.b() A.java\",\"31000\"\n"),
                30_000,
                "threshold"
            ).text(),
            Matchers.equalTo("30,000%\n")
        );
    }

    @Test
    void rejectsLibraryBelowThreshold() {
        final TexClaimNumber number = new TexClaimNumber(
            Arrays.asList(new FakeClaim("library", "ǩ/p.csv", "ǩ.")),
            name -> () -> new StringReader("\"Method\",\"Count\"\n\"ǩ.A.b() A.java\",\"19999\"\n"),
            20_000,
            "threshold"
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            number::text,
            "does not reject a library with fewer calls than the threshold"
        );
    }

    @Test
    void rejectsUnclaimedGroupAboveThreshold() {
        final TexClaimNumber number = new TexClaimNumber(
            Arrays.asList(new FakeClaim("library", "ď/p.csv", "ď.")),
            name -> () -> new StringReader(
                "\"Method\",\"Count\"\n\"ď.A.b() A.java\",\"50000\"\n\"org.ŝ.t.U.v() U.java\",\"12000\"\n\"org.ŝ.t.W.x() W.java\",\"12000\"\n"
            ),
            20_000,
            "threshold"
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            number::text,
            "does not reject a group of calls above the threshold that no claim covers"
        );
    }

    @Test
    void rejectsMethodInTwoClaims() {
        final TexClaimNumber number = new TexClaimNumber(
            Arrays.asList(
                new FakeClaim("library", "ŕ/p.csv", "org.ŕ"),
                new FakeClaim("older", "ŕ/p.csv", "org.ŕ.old")
            ),
            name -> () -> new StringReader("\"Method\",\"Count\"\n\"org.ŕ.old.A.b() A.java\",\"50000\"\n"),
            20_000,
            "threshold"
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            number::text,
            "does not reject a method that two claims cover"
        );
    }

    @Test
    void rejectsUnknownName() {
        final TexClaimNumber number = new TexClaimNumber(
            Arrays.asList(new FakeClaim("library", "ŧ/p.csv", "ŧ.")),
            name -> () -> new StringReader("\"Method\",\"Count\"\n\"ŧ.A.b() A.java\",\"20001\"\n"),
            20_000,
            "nőthing"
        );
        Assertions.assertThrows(
            IllegalArgumentException.class,
            number::text,
            "does not reject a number that it does not know"
        );
    }
}
