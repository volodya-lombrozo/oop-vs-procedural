package filter;

import filter.app.AppGitHub;
import filter.app.AppRemoteZip;
import filter.app.CachedApp;
import java.util.Arrays;
import java.util.Iterator;

/**
 * All nine profiled programs, in the order in which the paper lists them, each with the
 * libraries analyzed in its profile at the versions that the program resolved when we
 * profiled it, so that the paper and the filter take every version from one place.
 * A library that appeared in several programs is analyzed only in the program that used
 * its newest version.
 */
final class Programs implements Iterable<ProfiledProgram> {

    @Override
    public Iterator<ProfiledProgram> iterator() {
        return Arrays.asList(
            new ProfiledProgram(
                "azure-deer",
                "The raw binary of Apache Derby was downloaded from \\href{https://db.apache.org/derby/derby_downloads.html}{derby} without any user code and changes.",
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
                )
            ),
            new ProfiledProgram(
                "yellow-koala",
                "The raw binary of Apache Kafka was downloaded from \\href{https://kafka.apache.org/downloads}{kafka} without any user code and changes.",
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
                )
            ),
            new ProfiledProgram(
                "crimson-tortoise",
                "The raw binary of Apache Tomcat was downloaded from \\href{https://tomcat.apache.org/download-10.cgi}{tomcat}. This version is unchanged and does not include any user code; it served a servlet from the examples bundled with it.",
                new Framework(
                    "Apache Tomcat 10.1.8",
                    "tomcat/method-list-cpu.csv",
                    new CachedApp(
                        new AppGitHub(
                            "https://github.com/apache/tomcat.git",
                            "10.1.8"
                        )
                    ),
                    "org.apache.tomcat",
                    "org.apache.catalina",
                    "org.apache.coyote"
                )
            ),
            new ProfiledProgram(
                "emerald-squirrel",
                "The official Spring guide ``Building a RESTful Web Service'' on Spring Boot 3.0.0, without changes.",
                new Framework(
                    "Spring Framework 6.0.2",
                    "spring-mvc/method-list-cpu.csv",
                    new CachedApp(
                        new AppGitHub(
                            "https://github.com/spring-projects/spring-framework.git",
                            "v6.0.2"
                        )
                    ),
                    "org.springframework"
                )
            ),
            new ProfiledProgram(
                "tawny-tapir",
                "Manually written application based on the Takes Framework.",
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
                )
            ),
            new ProfiledProgram(
                "sapphire-sheep",
                "Manually written application based on the Struts 2 Framework.",
                new Framework(
                    "Struts 6.1.2",
                    "struts/method-list-cpu.csv",
                    new CachedApp(
                        new AppGitHub(
                            "https://github.com/apache/struts.git",
                            "STRUTS_6_1_2"
                        )
                    ),
                    "org.apache.struts2",
                    "com.opensymphony"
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
                )
            ),
            new ProfiledProgram(
                "mint-manatee",
                "Manually written application based on the Micronaut Framework.",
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
                    "Micronaut 3.9.3",
                    "micronaut/method-list-cpu.csv",
                    new CachedApp(
                        new AppGitHub(
                            "https://github.com/micronaut-projects/micronaut-core.git",
                            "v3.9.3"
                        )
                    ),
                    "io.micronaut"
                )
            ),
            new ProfiledProgram(
                "vanilla-vole",
                "Manually written application based on the VertX Framework.",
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
                            "netty-4.1.94.Final"
                        )
                    ),
                    "io.netty"
                )
            ),
            new ProfiledProgram(
                "black-donkey",
                "Manually written application based on the Dropwizard Framework, Version 4.0.1, with no resource of its own, so its plan requested the health check.",
//                new Framework(
//TODO: HIGH PERCENT OF NOT FOUND METHODS ~69. Some problems with that library.
//                    "Dropwizard 4.0.1",
//                    "dropwizard/method-list-cpu.csv",
//                    new CachedApp(
//                        new AppGitHub(
//                            "https://github.com/dropwizard/dropwizard.git",
//                            "v4.0.1"
//                        )
//                    ),
//                    "io.dropwizard"
//                ),
                new Framework(
                    "Jetty 11.0.15",
                    "dropwizard/method-list-cpu.csv",
                    new CachedApp(
                        new AppGitHub(
                            "https://github.com/eclipse/jetty.project.git",
                            "jetty-11.0.15"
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
//                ,
//                new Framework(
//                    "Jakarta Servlet 5.0.0",
//                    "dropwizard/method-list-cpu.csv",
//                    new CachedApp(
//                        new AppGitHub(
//                            "https://github.com/jakartaee/servlet.git",
//                            "5.0.0-RELEASE"
//                        )
//                    ),
//                    "jakarta.servlet"
//                )
            )
        ).iterator();
    }
}
