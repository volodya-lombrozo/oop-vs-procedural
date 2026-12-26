package filter;

import filter.claim.Claim;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class ExclusionsTest {

    @Test
    void leavesOutProxiesOfJdkInEveryProfile() {
        MatcherAssert.assertThat(
            "does not leave out the proxies of the JDK in the profile of every program",
            StreamSupport.stream(new Exclusions().spliterator(), false)
                .filter(claim -> "proxy".equals(claim.kind()))
                .map(Claim::profile)
                .collect(Collectors.toList()),
            Matchers.containsInAnyOrder(
                StreamSupport.stream(new Programs().spliterator(), false)
                    .map(ProfiledProgram::directory)
                    .toArray(String[]::new)
            )
        );
    }

    @Test
    void leavesProxyInPackageOfHibernateToOneClaimInDropwizardProfile() {
        final String method = String.format(
            "org.hibernate.boot.$Proxy%d.toString()Ljava/lang/String;",
            ThreadLocalRandom.current().nextInt(1, 999)
        );
        MatcherAssert.assertThat(
            "does not leave a proxy in a package of Hibernate to the proxies alone in the Dropwizard profile",
            Stream.concat(
                StreamSupport.stream(new Frameworks().spliterator(), false),
                StreamSupport.stream(new Exclusions().spliterator(), false)
            )
                .filter(claim -> "dropwizard".equals(claim.profile()))
                .filter(claim -> claim.covers(method))
                .map(Claim::kind)
                .collect(Collectors.toList()),
            Matchers.contains("proxy")
        );
    }

    @Test
    void leavesOutProxyInPackageOfSpringFramework() {
        MatcherAssert.assertThat(
            "does not leave out a proxy that the JDK put into a package of Spring Framework",
            StreamSupport.stream(new Exclusions().spliterator(), false)
                .filter(claim -> "proxy".equals(claim.kind()))
                .filter(claim -> "spring-mvc".equals(claim.profile()))
                .anyMatch(
                    claim -> claim.covers(
                        String.format(
                            "org.springframework.core.$Proxy%d.getRawType()Ljava/lang/reflect/Type;",
                            ThreadLocalRandom.current().nextInt(1, 999)
                        )
                    )
                ),
            Matchers.is(true)
        );
    }

    @Test
    void leavesProxyInPackageOfSpringFrameworkToOneClaim() {
        final String method = String.format(
            "org.springframework.core.$Proxy%d.hashCode()I",
            ThreadLocalRandom.current().nextInt(1, 999)
        );
        MatcherAssert.assertThat(
            "does not leave a proxy in a package of Spring Framework to the proxies alone",
            Stream.concat(
                StreamSupport.stream(new Frameworks().spliterator(), false),
                StreamSupport.stream(new Exclusions().spliterator(), false)
            )
                .filter(claim -> "spring-mvc".equals(claim.profile()))
                .filter(claim -> claim.covers(method))
                .map(Claim::kind)
                .collect(Collectors.toList()),
            Matchers.contains("proxy")
        );
    }

    @Test
    void leavesProxyInPackageOfApplicationToOneClaim() {
        final String method = String.format(
            "org.springframework.samples.petclinic.owner.$Proxy%d.findById(I)Ljava/lang/Object;",
            ThreadLocalRandom.current().nextInt(1, 999)
        );
        MatcherAssert.assertThat(
            "does not leave a proxy in a package of the application to the proxies alone",
            Stream.concat(
                StreamSupport.stream(new Frameworks().spliterator(), false),
                StreamSupport.stream(new Exclusions().spliterator(), false)
            )
                .filter(claim -> "spring-mvc".equals(claim.profile()))
                .filter(claim -> claim.covers(method))
                .map(Claim::kind)
                .collect(Collectors.toList()),
            Matchers.contains("proxy")
        );
    }

    @Test
    void leavesOutBrokerOfKafka() {
        MatcherAssert.assertThat(
            "does not leave out a class of the broker of Kafka as Scala code of the Kafka profile",
            StreamSupport.stream(new Exclusions().spliterator(), false)
                .filter(claim -> "scala".equals(claim.kind()))
                .filter(claim -> "kafka".equals(claim.profile()))
                .anyMatch(claim -> claim.covers("kafka.ŝerver.Ķafka$.main([Ljava/lang/String;)V")),
            Matchers.is(true)
        );
    }

    @Test
    void leavesOutScalaLibraryOfKafka() {
        MatcherAssert.assertThat(
            "does not leave out a class of the Scala library as Scala code of the Kafka profile",
            StreamSupport.stream(new Exclusions().spliterator(), false)
                .filter(claim -> "scala".equals(claim.kind()))
                .filter(claim -> "kafka".equals(claim.profile()))
                .anyMatch(claim -> claim.covers("scala.Ŏption.get()Ljava/lang/Object;")),
            Matchers.is(true)
        );
    }

    @Test
    void keepsPackageThatOnlyStartsWithKafka() {
        MatcherAssert.assertThat(
            "leaves out a package of the Kafka profile whose name only starts with the package of the broker",
            StreamSupport.stream(new Exclusions().spliterator(), false)
                .filter(claim -> "kafka".equals(claim.profile()))
                .anyMatch(claim -> claim.covers("kafkaesque.Ťrial.open()V")),
            Matchers.is(false)
        );
    }

    @Test
    void keepsPackageThatOnlyStartsWithScala() {
        MatcherAssert.assertThat(
            "leaves out a package of the Kafka profile whose name only starts with the package of Scala",
            StreamSupport.stream(new Exclusions().spliterator(), false)
                .filter(claim -> "kafka".equals(claim.profile()))
                .anyMatch(claim -> claim.covers("scalaz.Ŵ.run()V")),
            Matchers.is(false)
        );
    }

    @Test
    void namesNothingThatCoversNothing() {
        Assertions.assertDoesNotThrow(
            () -> new Exclusions().forEach(
                claim -> claim.covers(
                    String.format("ŋowhere.Ǩlass%d.run()V", ThreadLocalRandom.current().nextInt(1, 9999))
                )
            ),
            "holds a claim with a name that is empty or ends with a dot and thus covers nothing"
        );
    }
}
