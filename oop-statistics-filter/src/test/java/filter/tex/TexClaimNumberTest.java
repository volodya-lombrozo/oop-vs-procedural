package filter.tex;

import filter.claim.FakeClaim;
import filter.workload.Profile;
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
                    new FakeClaim("library", "ŵolf", "org.ŵ"),
                    new FakeClaim("jdk", "ŵolf", "java.")
                ),
                name -> new Profile(() -> new StringReader(
                    "class,method,descriptor,calls\njava.lang.Ä,b,()V,30001\norg.ŵ.C,d,()V,60002\norg.ŵ.C,e,()V,9999\n"
                )),
                name -> 1000L,
                20,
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
                Arrays.asList(new FakeClaim("dropped", "ĥ2", "org.ĥ2")),
                name -> new Profile(() -> new StringReader(
                    String.format(
                        "class,method,descriptor,calls\norg.ĥ2.Ŝ,run,()V,%d\njava.util.Ŷ,get,()V,17\n",
                        calls
                    )
                )),
                name -> 1000L,
                20,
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
                Arrays.asList(new FakeClaim("dropped", "ğnu", "org.ğ")),
                name -> new Profile(() -> new StringReader(
                    "class,method,descriptor,calls\norg.ğ.Q,w,()V,14\njava.util.E,r,()V,18377\n"
                )),
                name -> 1000L,
                20,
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
                    new FakeClaim("jdk", "à", "java."),
                    new FakeClaim("jdk", "ö", "java."),
                    new FakeClaim("library", "à", "ç."),
                    new FakeClaim("library", "ö", "ç.")
                ),
                name -> new Profile(() -> new StringReader(
                    name.startsWith("à")
                        ? "class,method,descriptor,calls\njava.a.B,c,()V,25000\nç.D,e,()V,75000\n"
                        : "class,method,descriptor,calls\njava.a.B,c,()V,62500\nç.D,e,()V,37500\n"
                )),
                name -> 1000L,
                20,
                "jdk-max"
            ).text(),
            Matchers.equalTo("62.5%\n")
        );
    }

    @Test
    void findsSmallestLibrary() {
        MatcherAssert.assertThat(
            "does not find the calls per request of the smallest library",
            new TexClaimNumber(
                Arrays.asList(
                    new FakeClaim("library", "ẑ", "ẑ.one"),
                    new FakeClaim("library", "ẑ", "ẑ.two")
                ),
                name -> new Profile(() -> new StringReader(
                    "class,method,descriptor,calls\nẑ.one.A,b,()V,20001\nẑ.two.C,d,()V,93117\n"
                )),
                name -> 1000L,
                20,
                "smallest-library"
            ).text(),
            Matchers.equalTo("20.0%\n")
        );
    }

    @Test
    void findsLargestUnclaimedGroup() {
        MatcherAssert.assertThat(
            "does not find the calls per request of the largest group that no claim covers",
            new TexClaimNumber(
                Arrays.asList(new FakeClaim("library", "ĵ", "ĵ.")),
                name -> new Profile(() -> new StringReader(
                    "class,method,descriptor,calls\nĵ.A,b,()V,40000\norg.ŷ.u.V,w,()V,700\norg.ŷ.u.X,y,()V,77\norg.ŷ.k.Z,z,()V,9000\n"
                )),
                name -> 1000L,
                20,
                "residual-max"
            ).text(),
            Matchers.equalTo("9.0%\n")
        );
    }

    @Test
    void printsThreshold() {
        MatcherAssert.assertThat(
            "does not print the threshold of calls per request",
            new TexClaimNumber(
                Arrays.asList(new FakeClaim("library", "ũ", "ũ.")),
                name -> new Profile(() -> new StringReader("class,method,descriptor,calls\nũ.A,b,()V,31000\n")),
                name -> 1000L,
                30,
                "threshold"
            ).text(),
            Matchers.equalTo("30%\n")
        );
    }

    @Test
    void rejectsLibraryBelowThreshold() {
        final TexClaimNumber number = new TexClaimNumber(
            Arrays.asList(new FakeClaim("library", "ǩ", "ǩ.")),
            name -> new Profile(() -> new StringReader("class,method,descriptor,calls\nǩ.A,b,()V,19999\n")),
            name -> 1000L,
            20,
            "threshold"
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            number::text,
            "does not reject a library with fewer calls per request than the threshold"
        );
    }

    @Test
    void rejectsUnclaimedGroupAboveThreshold() {
        final TexClaimNumber number = new TexClaimNumber(
            Arrays.asList(new FakeClaim("library", "ď", "ď.")),
            name -> new Profile(() -> new StringReader(
                "class,method,descriptor,calls\nď.A,b,()V,50000\norg.ŝ.t.U,v,()V,12000\norg.ŝ.t.W,x,()V,12000\n"
            )),
            name -> 1000L,
            20,
            "threshold"
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            number::text,
            "does not reject a group above the threshold of calls per request that no claim covers"
        );
    }

    @Test
    void rejectsClassesOfShortPackageThatTogetherPassThreshold() {
        final TexClaimNumber number = new TexClaimNumber(
            Arrays.asList(new FakeClaim("library", "ĝ", "ĝ.")),
            name -> new Profile(() -> new StringReader(
                "class,method,descriptor,calls\nĝ.A,b,()V,50000\njdk.pŕoxy2.$Proxy17,hashCode,()I,11003\njdk.pŕoxy2.$Proxy94,size,()I,9871\n"
            )),
            name -> 1000L,
            20,
            "threshold"
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            number::text,
            "does not reject a package of two components whose classes pass the threshold only together"
        );
    }

    @Test
    void rejectsMethodsOfBriefPackageThatTogetherPassThreshold() {
        final TexClaimNumber number = new TexClaimNumber(
            Arrays.asList(new FakeClaim("library", "ł", "ł.")),
            name -> new Profile(() -> new StringReader(
                "class,method,descriptor,calls\nł.A,b,()V,50000\nœgnl.Ŋode,read,()V,13207\nœgnl.Ŋode,write,()V,7919\n"
            )),
            name -> 1000L,
            20,
            "threshold"
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            number::text,
            "does not reject a package of one component whose methods pass the threshold only together"
        );
    }

    @Test
    void rejectsClassesWithoutPackageThatTogetherPassThreshold() {
        final TexClaimNumber number = new TexClaimNumber(
            Arrays.asList(new FakeClaim("library", "ń", "ń.")),
            name -> new Profile(() -> new StringReader(
                "class,method,descriptor,calls\nń.A,b,()V,50000\nŤop,spin,()V,10411\nĒnd,halt,()V,9593\n"
            )),
            name -> 1000L,
            20,
            "threshold"
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            number::text,
            "does not reject classes without a package that pass the threshold only together"
        );
    }

    @Test
    void rejectsMethodInTwoClaims() {
        final TexClaimNumber number = new TexClaimNumber(
            Arrays.asList(
                new FakeClaim("library", "ŕ", "org.ŕ"),
                new FakeClaim("older", "ŕ", "org.ŕ.old")
            ),
            name -> new Profile(() -> new StringReader("class,method,descriptor,calls\norg.ŕ.old.A,b,()V,50000\n")),
            name -> 1000L,
            20,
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
            Arrays.asList(new FakeClaim("library", "ŧ", "ŧ.")),
            name -> new Profile(() -> new StringReader("class,method,descriptor,calls\nŧ.A,b,()V,20001\n")),
            name -> 1000L,
            20,
            "nőthing"
        );
        Assertions.assertThrows(
            IllegalArgumentException.class,
            number::text,
            "does not reject a number that it does not know"
        );
    }

    @Test
    void dividesCallsOfLibraryByRequests() {
        final long requests = new Random().nextInt(900) + 100;
        MatcherAssert.assertThat(
            "does not divide the calls of a library by the requests that its program served",
            new TexClaimNumber(
                Arrays.asList(new FakeClaim("library", "ŭ", "ŭ.")),
                name -> new Profile(() -> new StringReader(
                    String.format("class,method,descriptor,calls\nŭ.A,b,()V,%d\n", requests * 47 + requests / 2)
                )),
                name -> requests,
                20,
                "smallest-library"
            ).text(),
            Matchers.equalTo("47.5%\n")
        );
    }

    @Test
    void rejectsLightLibraryBelowThreshold() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new TexClaimNumber(
                Arrays.asList(new FakeClaim("light", "ŏtter", "org.ŏ")),
                name -> new Profile(() -> new StringReader(
                    "class,method,descriptor,calls\norg.ŏ.Ďen,dig,()V,19999\n"
                )),
                name -> 1000L,
                20,
                "threshold"
            ).text(),
            "does not reject a library below the floor that makes no more calls per request than the threshold"
        );
    }
}
