package filter;

import filter.app.AppGitHub;
import filter.app.AppRemoteZip;
import filter.app.CachedApp;
import filter.maven.MavenGroups;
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
                "Spring PetClinic, the sample application of the Spring team, on Spring Boot 3.0.0, without changes.",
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
                            "spring-aspects",
                            "spring-beans",
                            "spring-context",
                            "spring-context-support",
                            "spring-core",
                            "spring-expression",
                            "spring-jcl",
                            "spring-jdbc",
                            "spring-orm",
                            "spring-tx",
                            "spring-web",
                            "spring-webmvc"
                        )
                    ),
                    "org.apache.commons.logging",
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
                            "spring-boot-actuator",
                            "spring-boot-actuator-autoconfigure",
                            "spring-boot-autoconfigure",
                            "spring-boot-loader"
                        )
                    ),
                    "org.springframework.boot"
                ),
                new Framework(
                    "Spring Data Commons 3.0.0",
                    "spring-mvc",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/spring-projects/spring-data-commons.git",
                                "3.0.0"
                            )
                        ),
                        new MavenJars(
                            "org.springframework.data",
                            "3.0.0",
                            "spring-data-commons"
                        )
                    ),
                    "org.springframework.data.annotation",
                    "org.springframework.data.aot",
                    "org.springframework.data.auditing",
                    "org.springframework.data.config",
                    "org.springframework.data.convert",
                    "org.springframework.data.crossstore",
                    "org.springframework.data.domain",
                    "org.springframework.data.geo",
                    "org.springframework.data.history",
                    "org.springframework.data.mapping",
                    "org.springframework.data.projection",
                    "org.springframework.data.querydsl",
                    "org.springframework.data.repository",
                    "org.springframework.data.spel",
                    "org.springframework.data.support",
                    "org.springframework.data.transaction",
                    "org.springframework.data.type",
                    "org.springframework.data.util",
                    "org.springframework.data.web"
                ),
                new Framework(
                    "Spring Data JPA 3.0.0",
                    "spring-mvc",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/spring-projects/spring-data-jpa.git",
                                "3.0.0"
                            )
                        ),
                        new MavenJars(
                            "org.springframework.data",
                            "3.0.0",
                            "spring-data-jpa"
                        )
                    ),
                    "org.springframework.data.jpa"
                ),
                new Framework(
                    "Hibernate Validator 8.0.0.Final",
                    "spring-mvc",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/hibernate/hibernate-validator.git",
                                "8.0.0.Final"
                            )
                        ),
                        new MavenJars(
                            "org.hibernate.validator",
                            "8.0.0.Final",
                            "hibernate-validator"
                        )
                    ),
                    "org.hibernate.validator"
                ),
                new Framework(
                    "H2 2.1.214",
                    "spring-mvc",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/h2database/h2database.git",
                                "version-2.1.214"
                            )
                        ),
                        new MavenJars(
                            "com.h2database",
                            "2.1.214",
                            "h2"
                        )
                    ),
                    "org.h2"
                ),
                new Framework(
                    "HikariCP 5.0.1",
                    "spring-mvc",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/brettwooldridge/HikariCP.git",
                                "HikariCP-5.0.1"
                            )
                        ),
                        new MavenJars(
                            "com.zaxxer",
                            "5.0.1",
                            "HikariCP"
                        )
                    ),
                    "com.zaxxer.hikari"
                ),
                new Framework(
                    "Thymeleaf 3.1.0.RELEASE",
                    "spring-mvc",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/thymeleaf/thymeleaf.git",
                                "thymeleaf-3.1.0.RELEASE"
                            )
                        ),
                        new MavenJars(
                            "org.thymeleaf",
                            "3.1.0.RELEASE",
                            "thymeleaf",
                            "thymeleaf-spring6"
                        )
                    ),
                    "org.thymeleaf"
                ),
                new Framework(
                    "Unbescape 1.1.6.RELEASE",
                    "spring-mvc",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/unbescape/unbescape.git",
                                "unbescape-1.1.6.RELEASE"
                            )
                        ),
                        new MavenJars(
                            "org.unbescape",
                            "1.1.6.RELEASE",
                            "unbescape"
                        )
                    ),
                    "org.unbescape"
                ),
                new Framework(
                    "Micrometer 1.10.2",
                    "spring-mvc",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/micrometer-metrics/micrometer.git",
                                "v1.10.2"
                            )
                        ),
                        new MavenJars(
                            "io.micrometer",
                            "1.10.2",
                            "micrometer-commons",
                            "micrometer-core",
                            "micrometer-observation"
                        )
                    ),
                    "io.micrometer"
                )
            ),
            new ProfiledProgram(
                "sapphire-sheep",
                "The Showcase of Apache Struts 6.1.2, the sample application that the Struts team publishes, on Jetty 10.0.15, without changes.",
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
                            "struts2-core",
                            "struts2-async-plugin",
                            "struts2-sitemesh-plugin",
                            "struts2-spring-plugin"
                        )
                    ),
                    "com.opensymphony.xwork2",
                    "org.apache.struts2.RequestUtils",
                    "org.apache.struts2.ServletActionContext",
                    "org.apache.struts2.StrutsConstants",
                    "org.apache.struts2.StrutsException",
                    "org.apache.struts2.StrutsStatics",
                    "org.apache.struts2.action",
                    "org.apache.struts2.async",
                    "org.apache.struts2.components",
                    "org.apache.struts2.config",
                    "org.apache.struts2.conversion",
                    "org.apache.struts2.dispatcher",
                    "org.apache.struts2.factory",
                    "org.apache.struts2.interceptor",
                    "org.apache.struts2.result",
                    "org.apache.struts2.sitemesh",
                    "org.apache.struts2.spring",
                    "org.apache.struts2.url",
                    "org.apache.struts2.util",
                    "org.apache.struts2.views"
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
                    "FreeMarker 2.3.31",
                    "struts",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/apache/freemarker.git",
                                "v2.3.31"
                            )
                        ),
                        new MavenJars(
                            "org.freemarker",
                            "2.3.31",
                            "freemarker"
                        )
                    ),
                    "freemarker"
                ),
                new Framework(
                    "SiteMesh 2.4.2",
                    "struts",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/sitemesh/sitemesh2.git",
                                "2.4.2"
                            )
                        ),
                        new MavenJars(
                            "opensymphony",
                            "2.4.2",
                            "sitemesh"
                        )
                    ),
                    "com.opensymphony.module.sitemesh",
                    "com.opensymphony.sitemesh"
                ),
                new Framework(
                    "Log4j 2.19.0",
                    "struts",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/apache/logging-log4j2.git",
                                "rel/2.19.0"
                            )
                        ),
                        new MavenJars(
                            "org.apache.logging.log4j",
                            "2.19.0",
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
                "Micronaut Launch 3.9.3, the service of the Micronaut team that generates projects, with its sources unchanged and its web module built with Maven.",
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
                    "reactor.core",
                    "reactor.util"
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
                            "micronaut-validation",
                            "micronaut-websocket"
                        )
                    ),
                    "io.micronaut.aop",
                    "io.micronaut.asm",
                    "io.micronaut.buffer",
                    "io.micronaut.caffeine",
                    "io.micronaut.context",
                    "io.micronaut.core",
                    "io.micronaut.discovery",
                    "io.micronaut.health",
                    "io.micronaut.http",
                    "io.micronaut.inject",
                    "io.micronaut.jackson",
                    "io.micronaut.json",
                    "io.micronaut.logging",
                    "io.micronaut.reactive",
                    "io.micronaut.retry",
                    "io.micronaut.runtime",
                    "io.micronaut.scheduling",
                    "io.micronaut.validation",
                    "io.micronaut.web",
                    "io.micronaut.websocket"
                ),
                new Framework(
                    "SnakeYAML 2.0",
                    "micronaut",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://bitbucket.org/snakeyaml/snakeyaml.git",
                                "snakeyaml-2.0"
                            )
                        ),
                        new MavenJars(
                            "org.yaml",
                            "2.0",
                            "snakeyaml"
                        )
                    ),
                    "org.yaml.snakeyaml"
                ),
                new Framework(
                    "Commons Compress 1.21",
                    "micronaut",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/apache/commons-compress.git",
                                "rel/1.21"
                            )
                        ),
                        new MavenJars(
                            "org.apache.commons",
                            "1.21",
                            "commons-compress"
                        )
                    ),
                    "org.apache.commons.compress"
                ),
                new Framework(
                    "Rocker 1.3.0",
                    "micronaut",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/fizzed/rocker.git",
                                "v1.3.0"
                            )
                        ),
                        new MavenJars(
                            "com.fizzed",
                            "1.3.0",
                            "rocker-runtime"
                        )
                    ),
                    "com.fizzed.rocker"
                ),
                new Framework(
                    "Java Diff Utils 4.10",
                    "micronaut",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/java-diff-utils/java-diff-utils.git",
                                "java-diff-utils-parent-4.10"
                            )
                        ),
                        new MavenJars(
                            "io.github.java-diff-utils",
                            "4.10",
                            "java-diff-utils"
                        )
                    ),
                    "com.github.difflib"
                )
            ),
            new ProfiledProgram(
                "vanilla-vole",
                "The web API service example of the Vert.x team, a manager of transactions, where we changed only the port, fixed in its source, and the level of its logging.",
                new Framework(
                    "Vert.x 4.4.4",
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
                            "vertx-core"
                        )
                    ),
                    "io.vertx.core"
                ),
                new Framework(
                    "Vert.x Web 4.4.4",
                    "vertx",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/vert-x3/vertx-web.git",
                                "4.4.4"
                            )
                        ),
                        new MavenJars(
                            "io.vertx",
                            "4.4.4",
                            "vertx-web",
                            "vertx-web-api-service",
                            "vertx-web-common",
                            "vertx-web-openapi",
                            "vertx-web-validation"
                        )
                    ),
                    "io.vertx.ext.web"
                ),
                new Framework(
                    "Vert.x JSON Schema 4.4.4",
                    "vertx",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/eclipse-vertx/vertx-json-schema.git",
                                "4.4.4"
                            )
                        ),
                        new MavenJars(
                            "io.vertx",
                            "4.4.4",
                            "vertx-json-schema"
                        )
                    ),
                    "io.vertx.json.schema"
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
                "The example application in the repository of Dropwizard 4.0.1, which the Dropwizard team maintains, without changes.",
                new Framework(
                    "Dropwizard 4.0.1",
                    "dropwizard",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/dropwizard/dropwizard.git",
                                "v4.0.1"
                            )
                        ),
                        new MavenJars(
                            "io.dropwizard",
                            "4.0.1",
                            "dropwizard-auth",
                            "dropwizard-core",
                            "dropwizard-db",
                            "dropwizard-hibernate",
                            "dropwizard-jackson",
                            "dropwizard-jersey",
                            "dropwizard-jetty",
                            "dropwizard-lifecycle",
                            "dropwizard-logging",
                            "dropwizard-metrics",
                            "dropwizard-metrics-graphite",
                            "dropwizard-request-logging",
                            "dropwizard-servlets",
                            "dropwizard-util",
                            "dropwizard-validation",
                            "dropwizard-views",
                            "dropwizard-views-freemarker",
                            "dropwizard-views-mustache"
                        )
                    ),
                    "io.dropwizard.assets",
                    "io.dropwizard.auth",
                    "io.dropwizard.configuration",
                    "io.dropwizard.core",
                    "io.dropwizard.db",
                    "io.dropwizard.health",
                    "io.dropwizard.hibernate",
                    "io.dropwizard.http2",
                    "io.dropwizard.jackson",
                    "io.dropwizard.jersey",
                    "io.dropwizard.jetty",
                    "io.dropwizard.lifecycle",
                    "io.dropwizard.logging",
                    "io.dropwizard.metrics.common",
                    "io.dropwizard.metrics.graphite",
                    "io.dropwizard.migrations",
                    "io.dropwizard.request",
                    "io.dropwizard.servlets",
                    "io.dropwizard.util",
                    "io.dropwizard.validation",
                    "io.dropwizard.views"
                ),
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
                        new MavenGroups(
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
                            ),
                            new MavenJars(
                                "org.eclipse.jetty.http2",
                                "11.0.15",
                                "http2-hpack"
                            )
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
                            "metrics-graphite",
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
                    "io.dropwizard.metrics.jetty11",
                    "io.dropwizard.metrics.servlets"
                ),
                new Framework(
                    "Jersey 3.0.10",
                    "dropwizard",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/eclipse-ee4j/jersey.git",
                                "3.0.10"
                            )
                        ),
                        new MavenGroups(
                            new MavenJars(
                                "org.glassfish.jersey.core",
                                "3.0.10",
                                "jersey-common",
                                "jersey-server"
                            ),
                            new MavenJars(
                                "org.glassfish.jersey.containers",
                                "3.0.10",
                                "jersey-container-servlet",
                                "jersey-container-servlet-core"
                            ),
                            new MavenJars(
                                "org.glassfish.jersey.inject",
                                "3.0.10",
                                "jersey-hk2"
                            )
                        )
                    ),
                    "org.glassfish.jersey"
                ),
                new Framework(
                    "HK2 3.0.4",
                    "dropwizard",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/eclipse-ee4j/glassfish-hk2.git",
                                "3.0.4-RELEASE"
                            )
                        ),
                        new MavenJars(
                            "org.glassfish.hk2",
                            "3.0.4",
                            "hk2-api",
                            "hk2-locator",
                            "hk2-utils"
                        )
                    ),
                    "org.glassfish.hk2",
                    "org.jvnet.hk2"
                ),
                new Framework(
                    "Hibernate ORM 6.1.7.Final",
                    "dropwizard",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/hibernate/hibernate-orm.git",
                                "6.1.7"
                            )
                        ),
                        new MavenJars(
                            "org.hibernate.orm",
                            "6.1.7.Final",
                            "hibernate-core"
                        )
                    ),
                    new OrmNames().prefixes()
                ),
                new Framework(
                    "JBoss Logging 3.5.1.Final",
                    "dropwizard",
                    new Release(
                        new CachedApp(
                            new AppGitHub(
                                "https://github.com/jboss-logging/jboss-logging.git",
                                "3.5.1.Final"
                            )
                        ),
                        new MavenJars(
                            "org.jboss.logging",
                            "3.5.1.Final",
                            "jboss-logging"
                        )
                    ),
                    "org.jboss.logging"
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
