package filter;

import filter.app.AppGitHub;
import filter.app.AppRemoteZip;
import filter.app.CachedApp;
import filter.selection.Pick;
import java.util.Arrays;
import java.util.Iterator;

/**
 * All frameworks that we picked by hand for the study, in the order in which the paper
 * lists them, each at the version that we profiled: the eight that the programs run on
 * and H2, whose profile we left out.
 */
final class Picks implements Iterable<Pick> {

    @Override
    public Iterator<Pick> iterator() {
        return Arrays.asList(
            new Pick(
                "Derby",
                "apache/derby",
                "db.apache.org/derby",
                new CachedApp(
                    new AppRemoteZip(
                        "https://archive.apache.org/dist/db/derby/db-derby-10.16.1.1/db-derby-10.16.1.1-src.zip",
                        "https://github.com/apache/derby.git"
                    )
                )
            ),
            new Pick(
                "Kafka",
                "apache/kafka",
                "kafka.apache.org",
                new CachedApp(new AppGitHub("https://github.com/apache/kafka.git", "3.4.0"))
            ),
            new Pick(
                "Tomcat",
                "apache/tomcat",
                "tomcat.apache.org",
                new CachedApp(new AppGitHub("https://github.com/apache/tomcat.git", "10.1.8"))
            ),
            new Pick(
                "Spring MVC",
                "spring-projects/spring-framework",
                "spring.io",
                new CachedApp(
                    new AppGitHub("https://github.com/spring-projects/spring-framework.git", "v6.0.2")
                )
            ),
            new Pick(
                "Struts",
                "apache/struts",
                "struts.apache.org",
                new CachedApp(new AppGitHub("https://github.com/apache/struts.git", "STRUTS_6_1_2"))
            ),
            new Pick(
                "Micronaut",
                "micronaut-projects/micronaut-core",
                "micronaut.io",
                new CachedApp(
                    new AppGitHub("https://github.com/micronaut-projects/micronaut-core.git", "v3.9.3")
                )
            ),
            new Pick(
                "Vert.x",
                "eclipse-vertx/vert.x",
                "vertx.io",
                new CachedApp(new AppGitHub("https://github.com/eclipse-vertx/vert.x.git", "4.4.4"))
            ),
            new Pick(
                "Dropwizard",
                "dropwizard/dropwizard",
                "dropwizard.io",
                new CachedApp(new AppGitHub("https://github.com/dropwizard/dropwizard.git", "v4.0.1"))
            ),
            new Pick(
                "H2",
                "h2database/h2database",
                "h2database.com",
                new CachedApp(
                    new AppGitHub("https://github.com/h2database/h2database.git", "version-2.1.214")
                )
            )
        ).iterator();
    }
}
