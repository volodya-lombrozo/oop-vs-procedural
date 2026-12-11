package filter.workload;

import filter.runs.Traces;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Iterator;

/**
 * The workloads of all profiled programs, in the order in which the paper lists the
 * programs, each with its plan, the directory of its traced runs, and the methods that handle
 * its requests, one call per request.
 */
public final class Workloads implements Iterable<Workload> {

    private final Path plans;

    private final Path runs;

    private final int count;

    public Workloads(final Path plans, final Path runs, final int count) {
        this.plans = plans;
        this.runs = runs;
        this.count = count;
    }

    @Override
    public Iterator<Workload> iterator() {
        return Arrays.asList(
            this.workload(
                "azure-deer",
                "derby/Apache-Derby.jmx",
                "derby",
                "org.apache.derby.impl.sql.execute.UpdateResultSet.open()V",
                "org.apache.derby.impl.drda.DRDAConnThread.parseOPNQRY()Lorg/apache/derby/impl/drda/Pkgnamcsn;"
            ),
            this.workload(
                "yellow-koala",
                "kafka/Apache-Kafka.jmx",
                "kafka",
                "kafka.server.KafkaApis.handleProduceRequest(Lkafka/network/RequestChannel$Request;Lkafka/server/RequestLocal;)V"
            ),
            this.workload(
                "crimson-tortoise",
                "tomcat/Apache-Tomcat.jmx",
                "tomcat",
                "RequestInfoExample.doGet(Ljakarta/servlet/http/HttpServletRequest;Ljakarta/servlet/http/HttpServletResponse;)V"
            ),
            this.workload(
                "emerald-squirrel",
                "spring-mvc/Spring-PetClinic.jmx",
                "spring-mvc",
                "org.springframework.web.servlet.DispatcherServlet.doDispatch(Ljakarta/servlet/http/HttpServletRequest;Ljakarta/servlet/http/HttpServletResponse;)V"
            ),
            this.workload(
                "sapphire-sheep",
                "struts/Struts-Showcase.jmx",
                "struts",
                "org.apache.struts2.dispatcher.Dispatcher.serviceAction(Ljavax/servlet/http/HttpServletRequest;Ljavax/servlet/http/HttpServletResponse;Lorg/apache/struts2/dispatcher/mapper/ActionMapping;)V"
            ),
            this.workload(
                "mint-manatee",
                "micronaut/Micronaut-Launch.jmx",
                "micronaut",
                "io.micronaut.http.server.netty.RoutingInBoundHandler.channelRead0(Lio/netty/channel/ChannelHandlerContext;Lio/micronaut/http/HttpRequest;)V"
            ),
            this.workload(
                "vanilla-vole",
                "vertx/Vert-X-Transactions.jmx",
                "vertx",
                "io.vertx.ext.web.impl.RouterImpl.handle(Lio/vertx/core/http/HttpServerRequest;)V"
            ),
            this.workload(
                "black-donkey",
                "dropwizard/Dropwizard-Example.jmx",
                "dropwizard",
                "org.glassfish.jersey.servlet.ServletContainer.service(Ljakarta/servlet/http/HttpServletRequest;Ljakarta/servlet/http/HttpServletResponse;)V"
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
            new Plan(this.plans.resolve(plan)),
            new Profile(new Traces(this.runs.resolve(profile), this.count)),
            handlers
        );
    }
}
