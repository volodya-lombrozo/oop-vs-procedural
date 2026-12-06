package filter.workload;

import filter.csv.CSVLocal;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Iterator;

/**
 * The workloads of all nine profiled programs, in the order in which the paper lists the
 * programs, each with the directory of its plan and profile and the methods that handle
 * its requests, one call per request.
 */
public final class Workloads implements Iterable<Workload> {

    private final Path dir;

    public Workloads(final Path dir) {
        this.dir = dir;
    }

    @Override
    public Iterator<Workload> iterator() {
        return Arrays.asList(
            this.workload(
                "azure-deer",
                "derby/Apache-Derby.jmx",
                "derby",
                "org.apache.derby.impl.sql.execute.InsertResultSet.open()",
                "org.apache.derby.impl.drda.DRDAConnThread.parseOPNQRY()"
            ),
            this.workload(
                "yellow-koala",
                "kafka/Apache-Kafka.jmx",
                "kafka",
                "kafka.server.KafkaApis.handleProduceRequest(RequestChannel$Request, RequestLocal)"
            ),
            this.workload(
                "crimson-tortoise",
                "tomcat/Apache-Tomcat.jmx",
                "tomcat",
                "RequestInfoExample.doGet(HttpServletRequest, HttpServletResponse)"
            ),
            this.workload(
                "emerald-squirrel",
                "spring-mvc/Spring-MVC.jmx",
                "spring-mvc",
                "com.example.restservice.GreetingController.greeting(String)"
            ),
            this.workload(
                "tawny-tapir",
                "takes/Takes.jmx",
                "takes",
                "org.example.takes_example.TakesExampleApp$JsonResponse.act(Request)"
            ),
            this.workload(
                "sapphire-sheep",
                "struts/Struts-MVC.jmx",
                "struts",
                "com.github.volodya.action.HelloWorldAction.execute()"
            ),
            this.workload(
                "mint-manatee",
                "micronaut/Micronaut.jmx",
                "micronaut",
                "org.example.HelloController.index()"
            ),
            this.workload(
                "vanilla-vole",
                "vertx/Vert-X.jmx",
                "vertx",
                "org.example.vertx_starter.MainVerticle.handle(HttpServerRequest)"
            ),
            this.workload(
                "black-donkey",
                "dropwizard/Dropwizard.jmx",
                "dropwizard",
                "io.dropwizard.metrics.servlets.HealthCheckServlet.doGet(HttpServletRequest, HttpServletResponse)"
            )
        ).iterator();
    }

    private Workload workload(
        final String program,
        final String plan,
        final String profile,
        final String... handlers
    ) {
        return new ProfiledWorkload(
            program,
            new Plan(this.dir.resolve(plan)),
            new Profile(new CSVLocal(this.dir, String.format("%s/method-list-cpu.csv", profile))),
            handlers
        );
    }
}
