package filter;

import filter.claim.Claim;
import filter.claim.Excluded;
import java.util.Arrays;
import java.util.Iterator;

/**
 * Every part of the profiles that the study leaves out, each with the kind of its reason:
 * the Scala code of the Kafka broker, older copies of libraries that another program
 * analyzes at a newer version, the Servlet API, which the servers implement, and the loader
 * of Spring Boot, which reads classes from nested JARs and serves no request.
 * The classes of the JDK need no reason, since the agent counts none of their methods.
 */
final class Exclusions implements Iterable<Claim> {

    @Override
    public Iterator<Claim> iterator() {
        return Arrays.<Claim>asList(
            new Excluded("scala", "kafka", "kafka.", "scala."),
            new Excluded("older", "kafka", "com.yammer.metrics"),
            new Excluded(
                "older",
                "spring-mvc",
                "org.apache.tomcat",
                "org.apache.catalina",
                "org.apache.coyote",
                "org.apache.juli",
                "com.fasterxml.jackson.core",
                "com.fasterxml.jackson.databind",
                "ch.qos.logback"
            ),
            new Excluded("older", "struts", "org.eclipse.jetty", "org.apache.jasper"),
            new Excluded("older", "micronaut", "io.netty", "ch.qos.logback"),
            new Excluded("older", "vertx", "com.fasterxml.jackson.core", "com.fasterxml.jackson.databind"),
            new Excluded("api", "tomcat", "jakarta.servlet"),
            new Excluded("api", "spring-mvc", "jakarta.servlet"),
            new Excluded("api", "struts", "javax.servlet"),
            new Excluded("api", "dropwizard", "jakarta.servlet"),
            new Excluded("loader", "spring-mvc", "org.springframework.boot.loader")
        ).iterator();
    }
}
