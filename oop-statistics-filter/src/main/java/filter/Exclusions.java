package filter;

import filter.claim.Claim;
import filter.claim.Excluded;
import filter.claim.Proxies;
import java.util.Iterator;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Every part of the profiles that the study leaves out, each with the kind of its reason:
 * the Scala code of the Kafka broker, other copies of libraries that the study analyzes in
 * the profile of another program, the APIs of Jakarta EE, which the servers implement, the
 * classes of the applications, which are not libraries, with the pages that Jetty
 * compiles for one of them, and the proxies that the JDK generates while the program runs,
 * which have no sources and belong to no library, whatever package holds them, in the
 * profile of every program, so that they never reach the residual split into packages.
 * The classes of the JDK need no reason, since the agent counts none of their methods.
 */
final class Exclusions implements Iterable<Claim> {

    @Override
    public Iterator<Claim> iterator() {
        return Stream.concat(
            Stream.<Claim>of(
                new Excluded("scala", "kafka", "kafka", "scala"),
                new Excluded("copy", "kafka", "com.yammer.metrics"),
                new Excluded(
                    "copy",
                    "spring-mvc",
                    "org.apache.tomcat",
                    "org.apache.catalina",
                    "org.apache.coyote",
                    "org.apache.juli",
                    "com.fasterxml.jackson.core",
                    "com.fasterxml.jackson.databind",
                    "ch.qos.logback",
                    "org.jboss.logging"
                ),
                new Excluded("copy", "spring-mvc", new OrmNames().names()),
                new Excluded("copy", "struts", "org.eclipse.jetty", "org.apache.jasper", "org.springframework"),
                new Excluded(
                    "copy",
                    "micronaut",
                    "io.netty",
                    "ch.qos.logback",
                    "com.fasterxml.jackson.core",
                    "com.fasterxml.jackson.databind"
                ),
                new Excluded(
                    "copy",
                    "vertx",
                    "com.fasterxml.jackson.core",
                    "com.fasterxml.jackson.databind",
                    "ch.qos.logback"
                ),
                new Excluded("copy", "dropwizard", "org.h2", "org.hibernate.validator", "org.apache.tomcat.jdbc"),
                new Excluded("api", "tomcat", "jakarta.servlet"),
                new Excluded("api", "spring-mvc", "jakarta.servlet"),
                new Excluded("api", "struts", "javax.servlet"),
                new Excluded("api", "dropwizard", "jakarta.ws.rs"),
                new Excluded("application", "spring-mvc", "org.springframework.samples.petclinic"),
                new Excluded("application", "struts", "org.apache.struts2.showcase", "org.apache.jsp"),
                new Excluded("application", "micronaut", "io.micronaut.starter"),
                new Excluded("application", "vertx", "io.vertx.examples"),
                new Excluded("application", "dropwizard", "com.example.helloworld")
            ),
            StreamSupport.stream(new Programs().spliterator(), false)
                .map(program -> new Proxies(program.directory()))
        ).iterator();
    }
}
