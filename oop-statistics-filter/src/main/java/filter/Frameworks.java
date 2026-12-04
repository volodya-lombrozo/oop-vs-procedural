package filter;

import filter.app.AppGitHub;
import filter.app.AppRemoteZip;
import filter.app.CachedApp;
import java.util.Arrays;
import java.util.Iterator;

/**
 * All frameworks of the study, each with its profile, its sources, and its packages,
 * in the order in which the CSV files and the paper list them.
 */
final class Frameworks implements Iterable<Framework> {

    @Override
    public Iterator<Framework> iterator() {
        return Arrays.asList(
            new Framework(
                "Apache Derby 10.16.1.1",
                "derby/method-list-cpu.csv",
                new CachedApp(
                    new AppRemoteZip(
                        "https://archive.apache.org/dist/db/derby/db-derby-10.16.1.1/db-derby-10.16.1.1-src.zip",
                        "https://github.com/apache/derby.git"
                    )
                ),
                "org.apache.derby"
            ),
            new Framework(
                "Apache Kafka 3.4.0",
                "kafka/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/apache/kafka.git",
                        "3.4.0"
                    )
                ),
                "org.apache.kafka"
            ),
            new Framework(
                "Apache Tomcat 10.1.8",
                "tomcat/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/apache/tomcat.git",
                        "10.1.8"
                    )
                ),
                "org.apache.tomcat"
            ),
            new Framework(
                "Apache Catalina 10.1.8",
                "tomcat/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/apache/tomcat.git",
                        "10.1.8"
                    )
                ),
                "org.apache.catalina"
            ),
            new Framework(
                "Apache Coyote 10.1.8",
                "tomcat/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/apache/tomcat.git",
                        "10.1.8"
                    )
                ),
                "org.apache.coyote"
            ),
            new Framework(
                "Spring Framework 5.3.27",
                "spring-mvc/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/spring-projects/spring-framework.git",
                        "v5.3.27"
                    )
                ),
                "org.springframework"
            ),
            new Framework(
                "Jackson Databind 2.13.5",
                "spring-mvc/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/FasterXML/jackson-databind.git",
                        "jackson-databind-2.13.5"
                    )
                ),
                "com.fasterxml.jackson.databind"
            ),
            new Framework(
                "Jackson Core 2.13.5",
                "spring-mvc/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/FasterXML/jackson-core.git",
                        "jackson-core-2.13.5"
                    )
                ),
                "com.fasterxml.jackson.core"
            ),
            new Framework(
                "Apache Tomcat 9.0.75",
                "spring-mvc/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/apache/tomcat.git",
                        "9.0.75"
                    )
                ),
                "org.apache.tomcat"
            ),
            new Framework(
                "Apache Catalina 9.0.75",
                "spring-mvc/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/apache/tomcat.git",
                        "9.0.75"
                    )
                ),
                "org.apache.catalina"
            ),
            new Framework(
                "Apache Coyote 9.0.75",
                "spring-mvc/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/apache/tomcat.git",
                        "9.0.75"
                    )
                ),
                "org.apache.coyote"
            ),
            new Framework(
                "Takes 1.24.4",
                "takes/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/yegor256/takes.git",
                        "1.24.4"
                    )
                ),
                "org.takes"
            ),
            new Framework(
                "Cactoos 0.54.0",
                "takes/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/yegor256/cactoos.git",
                        "0.54.0"
                    )
                ),
                "org.cactoos"
            ),
            new Framework(
                "Opensymphony 2.4.2",
                "struts/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/apache/struts.git",
                        "STRUTS_6_1_2"
                    )
                ),
                "com.opensymphony"
            ),
            new Framework(
                "Jetty 10.0.15",
                "struts/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/eclipse/jetty.project.git",
                        "jetty-10.0.15"
                    )
                ),
                "org.eclipse.jetty"
            ),
            new Framework(
                "Struts 6.1.2",
                "struts/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/apache/struts.git",
                        "STRUTS_6_1_2"
                    )
                ),
                "org.apache.struts2"
            ),
            new Framework(
                "OGNL 3.3.4",
                "struts/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/orphan-oss/ognl.git",
                        "OGNL_3_3_4"
                    )
                ),
                "ognl"
            ),
            new Framework(
                "Project Reactor 3.5.0",
                "micronaut/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/reactor/reactor-core.git",
                        "v3.5.0"
                    )
                ),
                "reactor.core"
            ),
            new Framework(
                "Netty 4.1.92.Final",
                "micronaut/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/netty/netty.git",
                        "netty-4.1.92.Final"
                    )
                ),
                "io.netty"
            ),
            new Framework(
                "Micronaut 3.9.3",
                "micronaut/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/micronaut-projects/micronaut-core.git",
                        "v3.9.3"
                    )
                ),
                "io.micronaut"
            ),
            new Framework(
                "Vert.X 4.4.4",
                "vertx/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/eclipse-vertx/vert.x.git",
                        "4.4.4"
                    )
                ),
                "io.vertx"
            ),
            new Framework(
                "Netty 4.1.94.Final",
                "vertx/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/netty/netty.git",
                        "netty-4.1.92.Final"
                    )
                ),
                "io.netty"
            ),
            new Framework(
                "Jackson Core 2.15.0",
                "vertx/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/FasterXML/jackson-core.git",
                        "jackson-core-2.15.0"
                    )
                ),
                "com.fasterxml.jackson.core"
            ),
//            new Framework(
//TODO: HIGH PERCENT OF NOT FOUND METHODS ~69. Some problems with that library.
//                "Dropwizard 4.0.1",
//                "dropwizard/method-list-cpu.csv",
//                new CachedApp(
//                    new AppGitHub(
//                        "https://github.com/dropwizard/dropwizard.git",
//                        "v4.0.1"
//                    )
//                ),
//                "io.dropwizard"
//            ),
            new Framework(
                "Jetty 11.0.15",
                "dropwizard/method-list-cpu.csv",
                new CachedApp(
                    new CachedApp(
                        new AppGitHub(
                            "https://github.com/eclipse/jetty.project.git",
                            "jetty-11.0.15"
                        )
                    )
                ),
                "org.eclipse.jetty"
            ),
            new Framework(
                "Jackson Core 2.15.2",
                "dropwizard/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/FasterXML/jackson-core.git",
                        "jackson-core-2.15.2"
                    )
                ),
                "com.fasterxml.jackson.core"
            ),
            new Framework(
                "Jackson Databind 2.15.2",
                "dropwizard/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/FasterXML/jackson-databind.git",
                        "jackson-databind-2.15.2"
                    )
                ),
                "com.fasterxml.jackson.databind"
            ),
            new Framework(
                "Logback 1.4.8",
                "dropwizard/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/qos-ch/logback.git",
                        "v_1.4.8"
                    )
                ),
                "ch.qos.logback"
            ),
            new Framework(
                "Dropwizard Metrics 4.2.19",
                "dropwizard/method-list-cpu.csv",
                new CachedApp(
                    new AppGitHub(
                        "https://github.com/dropwizard/metrics.git",
                        "v4.2.19"
                    )
                ),
                "com.codahale.metrics"
            )
//            ,
//            new Framework(
//                "Jakarta Servlet 5.0.0",
//                "dropwizard/method-list-cpu.csv",
//                new CachedApp(
//                    new AppGitHub(
//                        "https://github.com/jakartaee/servlet.git",
//                        "5.0.0-RELEASE"
//                    )
//                ),
//                "jakarta.servlet"
//            )
        ).iterator();
    }
}
