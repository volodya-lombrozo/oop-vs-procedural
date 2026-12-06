package filter;

import filter.app.AppGitHub;
import filter.app.AppRemoteZip;
import filter.app.CachedApp;
import java.util.Arrays;
import java.util.Iterator;

/**
 * All profiled programs, in the order in which the paper lists them, each with the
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
                ),
                new Framework(
                    "Reload4j 1.2.19",
                    "kafka/method-list-cpu.csv",
                    new CachedApp(
                        new AppGitHub(
                            "https://github.com/qos-ch/reload4j.git",
                            "v_1.2.19"
                        )
                    ),
                    "org.apache.log4j"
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
                    "org.apache.coyote",
                    "org.apache.juli"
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
                    "org.springframework.aop",
                    "org.springframework.aot",
                    "org.springframework.asm",
                    "org.springframework.beans",
                    "org.springframework.cache",
                    "org.springframework.cglib",
                    "org.springframework.context",
                    "org.springframework.core",
                    "org.springframework.dao",
                    "org.springframework.ejb",
                    "org.springframework.expression",
                    "org.springframework.format",
                    "org.springframework.http",
                    "org.springframework.instrument",
                    "org.springframework.javapoet",
                    "org.springframework.jca",
                    "org.springframework.jdbc",
                    "org.springframework.jms",
                    "org.springframework.jmx",
                    "org.springframework.jndi",
                    "org.springframework.lang",
                    "org.springframework.mail",
                    "org.springframework.messaging",
                    "org.springframework.mock",
                    "org.springframework.objenesis",
                    "org.springframework.orm",
                    "org.springframework.oxm",
                    "org.springframework.r2dbc",
                    "org.springframework.scheduling",
                    "org.springframework.scripting",
                    "org.springframework.stereotype",
                    "org.springframework.test",
                    "org.springframework.transaction",
                    "org.springframework.ui",
                    "org.springframework.util",
                    "org.springframework.validation",
                    "org.springframework.web"
                ),
                new Framework(
                    "Spring Boot 3.0.0",
                    "spring-mvc/method-list-cpu.csv",
                    new CachedApp(
                        new AppGitHub(
                            "https://github.com/spring-projects/spring-boot.git",
                            "v3.0.0"
                        )
                    ),
                    "org.springframework.boot"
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
                ),
                new Framework(
                    "Log4j 2.20.0",
                    "struts/method-list-cpu.csv",
                    new CachedApp(
                        new AppGitHub(
                            "https://github.com/apache/logging-log4j2.git",
                            "rel/2.20.0"
                        )
                    ),
                    "org.apache.logging.log4j"
                ),
                new Framework(
                    "Commons Text 1.10.0",
                    "struts/method-list-cpu.csv",
                    new CachedApp(
                        new AppGitHub(
                            "https://github.com/apache/commons-text.git",
                            "rel/commons-text-1.10.0"
                        )
                    ),
                    "org.apache.commons.text"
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
