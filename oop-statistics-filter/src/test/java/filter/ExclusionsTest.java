package filter;

import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.StreamSupport;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class ExclusionsTest {

    @Test
    void leavesOutProxiesOfJdkInSpringProfile() {
        MatcherAssert.assertThat(
            "does not leave out a proxy in a numbered package of the JDK as a proxy of the Spring profile",
            StreamSupport.stream(new Exclusions().spliterator(), false)
                .filter(claim -> "proxy".equals(claim.kind()))
                .filter(claim -> "spring-mvc".equals(claim.profile()))
                .anyMatch(
                    claim -> claim.covers(
                        String.format(
                            "jdk.proxy%d.$Proxy%d.annotationType()Ljava/lang/Class;",
                            ThreadLocalRandom.current().nextInt(1, 99),
                            ThreadLocalRandom.current().nextInt(1, 999)
                        )
                    )
                ),
            Matchers.is(true)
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
}
