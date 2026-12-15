package filter.claim;

import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class OriginTest {

    @Test
    void findsProxyInNumberedPackageOfJdk() {
        MatcherAssert.assertThat(
            "does not find a proxy in a package that the JDK numbers",
            new Origin(
                String.format(
                    "jdk.proxy%d.$Proxy%d.annotationType()Ljava/lang/Class;",
                    ThreadLocalRandom.current().nextInt(1, 9999),
                    ThreadLocalRandom.current().nextInt(0, 100_000)
                )
            ).proxy(),
            Matchers.is(true)
        );
    }

    @Test
    void findsProxyInPackageOfLibrary() {
        MatcherAssert.assertThat(
            "does not find a proxy that the JDK put into a package of a library",
            new Origin(
                String.format("ŏrg.ŝpring.core.$Proxy%d.hashCode()I", ThreadLocalRandom.current().nextInt(0, 100_000))
            ).proxy(),
            Matchers.is(true)
        );
    }

    @Test
    void findsProxyOutsideAnyPackage() {
        MatcherAssert.assertThat(
            "does not find a proxy that the JDK put outside any package",
            new Origin(
                String.format("$Proxy%d.ťoString()Ljava/lang/String;", ThreadLocalRandom.current().nextInt(0, 100_000))
            ).proxy(),
            Matchers.is(true)
        );
    }

    @Test
    void findsProxyNamedWithoutMethod() {
        MatcherAssert.assertThat(
            "does not find a proxy that a text names alone, without a method",
            new Origin(
                String.format("ŏrg.ŝpring.core.$Proxy%d", ThreadLocalRandom.current().nextInt(0, 100_000))
            ).proxy(),
            Matchers.is(true)
        );
    }

    @Test
    void findsProxyByItsConstructor() {
        MatcherAssert.assertThat(
            "does not find a proxy by its constructor",
            new Origin(
                String.format(
                    "ĵdk.ķ.$Proxy%d.<init>(Ljava/lang/reflect/InvocationHandler;)V",
                    ThreadLocalRandom.current().nextInt(0, 100_000)
                )
            ).proxy(),
            Matchers.is(true)
        );
    }

    @Test
    void skipsClassNamedLikeProxyWithoutNumber() {
        MatcherAssert.assertThat(
            "finds a proxy in a class that is named like one without a number",
            new Origin("ĥa.$Proxy.run()V").proxy(),
            Matchers.is(false)
        );
    }

    @Test
    void skipsClassNamedLikeProxyWithoutDollar() {
        MatcherAssert.assertThat(
            "finds a proxy in a class that is named like one without the dollar sign",
            new Origin(
                String.format("ĉe.Proxy%d.run()V", ThreadLocalRandom.current().nextInt(0, 100_000))
            ).proxy(),
            Matchers.is(false)
        );
    }

    @Test
    void skipsNestedClassNamedLikeProxy() {
        MatcherAssert.assertThat(
            "finds a proxy in a nested class of a library that is named like one",
            new Origin(
                String.format("ĵo.Outer$Proxy%d.run()V", ThreadLocalRandom.current().nextInt(0, 100_000))
            ).proxy(),
            Matchers.is(false)
        );
    }

    @Test
    void skipsClassThatOnlyStartsLikeProxy() {
        MatcherAssert.assertThat(
            "finds a proxy in a class whose name only starts like that of one",
            new Origin(
                String.format(
                    "ĝi.$Proxy%dFactory.make()Ljava/lang/Object;",
                    ThreadLocalRandom.current().nextInt(0, 100_000)
                )
            ).proxy(),
            Matchers.is(false)
        );
    }

    @Test
    void skipsClassThatOnlyEndsLikeProxy() {
        MatcherAssert.assertThat(
            "finds a proxy in a class whose name only ends like that of one",
            new Origin(
                String.format("cy.Moss$$Proxy%d.grow()V", ThreadLocalRandom.current().nextInt(0, 100_000))
            ).proxy(),
            Matchers.is(false)
        );
    }

    @Test
    void skipsClassNestedInProxy() {
        MatcherAssert.assertThat(
            "finds a proxy in a class nested in one, which the JDK never generates",
            new Origin(
                String.format("jdk.proxy2.$Proxy%d$Ŝlot.run()V", ThreadLocalRandom.current().nextInt(0, 100_000))
            ).proxy(),
            Matchers.is(false)
        );
    }

    @Test
    void skipsLambdaOfProxy() {
        MatcherAssert.assertThat(
            "finds a proxy in a lambda of one, which the JDK never generates",
            new Origin(
                String.format(
                    "ŏrg.ŝpring.core.$Proxy%d$$Lambda/0x0000000800c3.run()V",
                    ThreadLocalRandom.current().nextInt(0, 100_000)
                )
            ).proxy(),
            Matchers.is(false)
        );
    }

    @Test
    void skipsMethodNamedLikeProxy() {
        MatcherAssert.assertThat(
            "finds a proxy in an ordinary class because its method is named like one",
            new Origin(
                String.format("qw.Ŕeal.$Proxy%d()V", ThreadLocalRandom.current().nextInt(0, 100_000))
            ).proxy(),
            Matchers.is(false)
        );
    }

    @Test
    void skipsMethodThatReceivesProxy() {
        MatcherAssert.assertThat(
            "finds a proxy in an ordinary class because its method receives one",
            new Origin(
                String.format(
                    "qw.Ŕeal.wrap(Lŏrg/ŝpring/$Proxy%d;)V",
                    ThreadLocalRandom.current().nextInt(0, 100_000)
                )
            ).proxy(),
            Matchers.is(false)
        );
    }

    @Test
    void skipsMethodWhoseDescriptorNamesMethodOfProxy() {
        MatcherAssert.assertThat(
            "finds a proxy in an ordinary class because the text after its method names one",
            new Origin(
                String.format(
                    "qw.Ŕeal.wrap(jdk.proxy2.$Proxy%d.hashCode()I)V",
                    ThreadLocalRandom.current().nextInt(0, 100_000)
                )
            ).proxy(),
            Matchers.is(false)
        );
    }

    @Test
    void skipsClassInPackageNamedLikeProxy() {
        MatcherAssert.assertThat(
            "finds a proxy in an ordinary class because its package is named like one",
            new Origin(
                String.format("ŭm.$Proxy%d.io.Ŕeal.run()V", ThreadLocalRandom.current().nextInt(0, 100_000))
            ).proxy(),
            Matchers.is(false)
        );
    }

    @Test
    void skipsOrdinaryClassInNumberedPackageOfJdk() {
        MatcherAssert.assertThat(
            "finds a proxy in a class of a numbered package of the JDK that is not named as one",
            new Origin("jdk.proxy2.Ŵ.run()V").proxy(),
            Matchers.is(false)
        );
    }
}
