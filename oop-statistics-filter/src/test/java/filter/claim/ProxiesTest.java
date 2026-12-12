package filter.claim;

import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class ProxiesTest {

    @Test
    void coversProxyOfFirstPackage() {
        MatcherAssert.assertThat(
            "does not cover a proxy in the first package that the JDK numbers",
            new Proxies("ŝpring/p.csv").covers(
                String.format("jdk.proxy1.$Proxy%d.hashCode()I", ThreadLocalRandom.current().nextInt(1, 999))
            ),
            Matchers.is(true)
        );
    }

    @Test
    void coversProxyOfSecondPackage() {
        MatcherAssert.assertThat(
            "does not cover a proxy in the second package that the JDK numbers",
            new Proxies("ŝpring/p.csv").covers(
                String.format(
                    "jdk.proxy2.$Proxy%d.annotationType()Ljava/lang/Class;",
                    ThreadLocalRandom.current().nextInt(1, 999)
                )
            ),
            Matchers.is(true)
        );
    }

    @Test
    void coversProxyOfPackageWithAnyNumber() {
        MatcherAssert.assertThat(
            "does not cover a proxy in a package that the JDK numbers higher than two",
            new Proxies("ŵren-7").covers(
                String.format("jdk.proxy%d.$Proxy4.ťoString()V", ThreadLocalRandom.current().nextInt(3, 9999))
            ),
            Matchers.is(true)
        );
    }

    @Test
    void ignoresProxyInPackageOfLibrary() {
        MatcherAssert.assertThat(
            "covers a proxy that the JDK put into a package of a library",
            new Proxies("ŝpring/p.csv").covers(
                String.format("org.ŝpring.core.$Proxy%d.hashCode()I", ThreadLocalRandom.current().nextInt(1, 999))
            ),
            Matchers.is(false)
        );
    }

    @Test
    void ignoresOtherPackageOfJdk() {
        MatcherAssert.assertThat(
            "covers a method of a package of the JDK that holds no proxies",
            new Proxies("ĉrow").covers("jdk.internal.Ŵ.run()V"),
            Matchers.is(false)
        );
    }

    @Test
    void namesItsKind() {
        MatcherAssert.assertThat(
            "does not name the proxies as the reason to leave the calls out",
            new Proxies("ĝull-7").kind(),
            Matchers.equalTo("proxy")
        );
    }

    @Test
    void staysInItsProfile() {
        MatcherAssert.assertThat(
            "does not stay in the profile that it received",
            new Proxies("ĵay/þ.csv").profile(),
            Matchers.equalTo("ĵay/þ.csv")
        );
    }
}
