package filter;

import filter.claim.Claim;
import filter.claim.Excluded;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Every part of the profiles that the study leaves out, each with the kind of its reason:
 * the classes of the JDK, the agent of the profiler, the Scala code of the Kafka broker,
 * older copies of libraries that another program analyzes at a newer version, the library
 * of Dropwizard whose methods the parser mostly cannot find, and the whole profile of H2.
 */
final class Exclusions implements Iterable<Claim> {

    @Override
    public Iterator<Claim> iterator() {
        final List<String> analyzed = Arrays.asList(
            "derby", "kafka", "tomcat", "spring-mvc", "struts", "micronaut", "vertx", "dropwizard"
        );
        return Stream.concat(
            analyzed.stream().map(
                dir -> new Excluded(
                    "jdk",
                    this.profile(dir),
                    "java.", "javax.", "jdk.", "sun.", "com.sun."
                )
            ),
            Stream.of(
                new Excluded("agent", this.profile("tomcat"), "com.yourkit."),
                new Excluded("agent", this.profile("spring-mvc"), "com.yourkit."),
                new Excluded("agent", this.profile("dropwizard"), "com.yourkit."),
                new Excluded("scala", this.profile("kafka"), "kafka.", "scala."),
                new Excluded("older", this.profile("kafka"), "com.yammer.metrics"),
                new Excluded(
                    "older",
                    this.profile("spring-mvc"),
                    "org.apache.tomcat",
                    "org.apache.catalina",
                    "org.apache.coyote",
                    "org.apache.juli",
                    "com.fasterxml.jackson.core",
                    "com.fasterxml.jackson.databind",
                    "ch.qos.logback"
                ),
                new Excluded("older", this.profile("struts"), "org.eclipse.jetty"),
                new Excluded("older", this.profile("micronaut"), "io.netty", "ch.qos.logback"),
                new Excluded(
                    "older",
                    this.profile("vertx"),
                    "com.fasterxml.jackson.core",
                    "com.fasterxml.jackson.databind"
                ),
                new Excluded("unresolved", this.profile("dropwizard"), "io.dropwizard"),
                new Excluded("dropped", this.profile("h2"), "org.h2")
            )
        ).collect(Collectors.<Claim>toList()).iterator();
    }

    private String profile(final String dir) {
        return String.format("%s/method-list-cpu.csv", dir);
    }
}
