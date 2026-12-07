package filter;

import filter.app.AppGitHub;
import filter.app.AppRemoteZip;
import filter.app.CachedApp;
import filter.maven.MavenJars;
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
                    "derby",
                    new Release(
                        new CachedApp(
                            new AppRemoteZip(
                                "https://archive.apache.org/dist/db/derby/db-derby-10.16.1.1/db-derby-10.16.1.1-src.zip",
                                "https://github.com/apache/derby.git"
                            )
                        ),
                        new MavenJars(
                            "org.apache.derby",
                            "10.16.1.1",
                            "derby",
                            "derbynet",
                            "derbyshared",
                            "derbytools"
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
                    "kafka",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/apache/kafka.git",
                                "3.4.0"
                            )
                        ),
                        new MavenJars(
                            "org.apache.kafka",
                            "3.4.0",
                            "kafka-clients",
                            "kafka-server-common",
                            "kafka-raft",
                            "kafka-metadata",
                            "kafka-storage",
                            "kafka-storage-api",
                            "kafka-group-coordinator"
                        )
                    ),
                    "org.apache.kafka"
                ),
                new Framework(
                    "Reload4j 1.2.19",
                    "kafka",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/qos-ch/reload4j.git",
                                "v_1.2.19"
                            )
                        ),
                        new MavenJars(
                            "ch.qos.reload4j",
                            "1.2.19",
                            "reload4j"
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
                    "tomcat",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/apache/tomcat.git",
                                "10.1.8"
                            )
                        ),
                        new MavenJars(
                            "org.apache.tomcat",
                            "10.1.8",
                            "tomcat-api",
                            "tomcat-catalina",
                            "tomcat-coyote",
                            "tomcat-el-api",
                            "tomcat-jasper",
                            "tomcat-jasper-el",
                            "tomcat-jni",
                            "tomcat-juli",
                            "tomcat-servlet-api",
                            "tomcat-util",
                            "tomcat-util-scan",
                            "tomcat-websocket"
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
                    "spring-mvc",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/spring-projects/spring-framework.git",
                                "v6.0.2"
                            )
                        ),
                        new MavenJars(
                            "org.springframework",
                            "6.0.2",
                            "spring-aop",
                            "spring-beans",
                            "spring-context",
                            "spring-core",
                            "spring-expression",
                            "spring-web",
                            "spring-webmvc"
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
                    "spring-mvc",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/spring-projects/spring-boot.git",
                                "v3.0.0"
                            )
                        ),
                        new MavenJars(
                            "org.springframework.boot",
                            "3.0.0",
                            "spring-boot",
                            "spring-boot-autoconfigure",
                            "spring-boot-loader"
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
                    "struts",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/apache/struts.git",
                                "STRUTS_6_1_2"
                            )
                        ),
                        new MavenJars(
                            "org.apache.struts",
                            "6.1.2",
                            "struts2-core"
                        )
                    ),
                    "org.apache.struts2",
                    "com.opensymphony"
                ),
                new Framework(
                    "OGNL 3.3.4",
                    "struts",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/orphan-oss/ognl.git",
                                "OGNL_3_3_4"
                            )
                        ),
                        new MavenJars(
                            "ognl",
                            "3.3.4",
                            "ognl"
                        )
                    ),
                    "ognl"
                ),
                new Framework(
                    "Log4j 2.20.0",
                    "struts",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/apache/logging-log4j2.git",
                                "rel/2.20.0"
                            )
                        ),
                        new MavenJars(
                            "org.apache.logging.log4j",
                            "2.20.0",
                            "log4j-api",
                            "log4j-core"
                        )
                    ),
                    "org.apache.logging.log4j"
                ),
                new Framework(
                    "Commons Text 1.10.0",
                    "struts",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/apache/commons-text.git",
                                "rel/commons-text-1.10.0"
                            )
                        ),
                        new MavenJars(
                            "org.apache.commons",
                            "1.10.0",
                            "commons-text"
                        )
                    ),
                    "org.apache.commons.text"
                ),
                new Framework(
                    "Commons Lang 3.10",
                    "struts",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/apache/commons-lang.git",
                                "rel/commons-lang-3.10"
                            )
                        ),
                        new MavenJars(
                            "org.apache.commons",
                            "3.10",
                            "commons-lang3"
                        )
                    ),
                    "org.apache.commons.lang3"
                )
            ),
            new ProfiledProgram(
                "mint-manatee",
                "Manually written application based on the Micronaut Framework.",
                new Framework(
                    "Project Reactor 3.5.0",
                    "micronaut",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/reactor/reactor-core.git",
                                "v3.5.0"
                            )
                        ),
                        new MavenJars(
                            "io.projectreactor",
                            "3.5.0",
                            "reactor-core"
                        )
                    ),
                    "reactor.core"
                ),
                new Framework(
                    "Micronaut 3.9.3",
                    "micronaut",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/micronaut-projects/micronaut-core.git",
                                "v3.9.3"
                            )
                        ),
                        new MavenJars(
                            "io.micronaut",
                            "3.9.3",
                            "micronaut-aop",
                            "micronaut-buffer-netty",
                            "micronaut-context",
                            "micronaut-core",
                            "micronaut-core-reactive",
                            "micronaut-http",
                            "micronaut-http-client",
                            "micronaut-http-client-core",
                            "micronaut-http-netty",
                            "micronaut-http-server",
                            "micronaut-http-server-netty",
                            "micronaut-inject",
                            "micronaut-jackson-core",
                            "micronaut-jackson-databind",
                            "micronaut-json-core",
                            "micronaut-router",
                            "micronaut-runtime",
                            "micronaut-websocket"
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
                    "vertx",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/eclipse-vertx/vert.x.git",
                                "4.4.4"
                            )
                        ),
                        new MavenJars(
                            "io.vertx",
                            "4.4.4",
                            "vertx-auth-common",
                            "vertx-bridge-common",
                            "vertx-core",
                            "vertx-web",
                            "vertx-web-common"
                        )
                    ),
                    "io.vertx"
                ),
                new Framework(
                    "Netty 4.1.94.Final",
                    "vertx",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/netty/netty.git",
                                "netty-4.1.94.Final"
                            )
                        ),
                        new MavenJars(
                            "io.netty",
                            "4.1.94.Final",
                            "netty-buffer",
                            "netty-codec",
                            "netty-codec-dns",
                            "netty-codec-http",
                            "netty-codec-http2",
                            "netty-codec-socks",
                            "netty-common",
                            "netty-handler",
                            "netty-handler-proxy",
                            "netty-resolver",
                            "netty-resolver-dns",
                            "netty-transport",
                            "netty-transport-native-unix-common"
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
                    "dropwizard",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/eclipse/jetty.project.git",
                                "jetty-11.0.15"
                            )
                        ),
                        new MavenJars(
                            "org.eclipse.jetty",
                            "11.0.15",
                            "jetty-http",
                            "jetty-io",
                            "jetty-security",
                            "jetty-server",
                            "jetty-servlet",
                            "jetty-servlets",
                            "jetty-util"
                        )
                    ),
                    "org.eclipse.jetty"
                ),
                new Framework(
                    "Jackson Core 2.15.2",
                    "dropwizard",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/FasterXML/jackson-core.git",
                                "jackson-core-2.15.2"
                            )
                        ),
                        new MavenJars(
                            "com.fasterxml.jackson.core",
                            "2.15.2",
                            "jackson-core"
                        )
                    ),
                    "com.fasterxml.jackson.core"
                ),
                new Framework(
                    "Jackson Databind 2.15.2",
                    "dropwizard",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/FasterXML/jackson-databind.git",
                                "jackson-databind-2.15.2"
                            )
                        ),
                        new MavenJars(
                            "com.fasterxml.jackson.core",
                            "2.15.2",
                            "jackson-databind"
                        )
                    ),
                    "com.fasterxml.jackson.databind"
                ),
                new Framework(
                    "Logback 1.4.8",
                    "dropwizard",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/qos-ch/logback.git",
                                "v_1.4.8"
                            )
                        ),
                        new MavenJars(
                            "ch.qos.logback",
                            "1.4.8",
                            "logback-access",
                            "logback-classic",
                            "logback-core"
                        )
                    ),
                    "ch.qos.logback"
                ),
                new Framework(
                    "Dropwizard Metrics 4.2.19",
                    "dropwizard",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/dropwizard/metrics.git",
                                "v4.2.19"
                            )
                        ),
                        new MavenJars(
                            "io.dropwizard.metrics",
                            "4.2.19",
                            "metrics-annotation",
                            "metrics-core",
                            "metrics-healthchecks",
                            "metrics-jakarta-servlets",
                            "metrics-jersey3",
                            "metrics-jetty11",
                            "metrics-jmx",
                            "metrics-json",
                            "metrics-jvm",
                            "metrics-logback"
                        )
                    ),
                    "com.codahale.metrics",
                    "io.dropwizard.metrics"
                )
//                ,
//                new Framework(
//                    "Jakarta Servlet 5.0.0",
//                    "dropwizard",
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
