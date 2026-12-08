package filter.workload;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class PlanTest {

    @Test
    void sumsThreadsOfEnabledGroups(@TempDir final Path dir) throws IOException {
        final int first = new Random().nextInt(50) + 1;
        final int second = new Random().nextInt(50) + 1;
        MatcherAssert.assertThat(
            "does not sum the threads of the enabled thread groups",
            new Plan(
                Files.write(
                    dir.resolve("груз.jmx"),
                    String.format(
                        "<jmeterTestPlan><hashTree><ThreadGroup testclass=\"ThreadGroup\" enabled=\"true\"><stringProp name=\"ThreadGroup.num_threads\">%d</stringProp></ThreadGroup><hashTree/><ThreadGroup testclass=\"ThreadGroup\" enabled=\"true\"><stringProp name=\"ThreadGroup.num_threads\">%d</stringProp></ThreadGroup><hashTree/><ThreadGroup testclass=\"ThreadGroup\" enabled=\"false\"><stringProp name=\"ThreadGroup.num_threads\">1000</stringProp></ThreadGroup><hashTree/></hashTree></jmeterTestPlan>",
                        first,
                        second
                    ).getBytes(StandardCharsets.UTF_8)
                )
            ).threads(),
            Matchers.equalTo(first + second)
        );
    }

    @Test
    void readsPauseOfTimer(@TempDir final Path dir) throws IOException {
        final int delay = new Random().nextInt(5000) + 1;
        MatcherAssert.assertThat(
            "does not read the delay of the constant timer",
            new Plan(
                Files.write(
                    dir.resolve("pause.jmx"),
                    String.format(
                        "<jmeterTestPlan><hashTree><ThreadGroup testclass=\"ThreadGroup\" enabled=\"true\"/><hashTree><ConstantTimer testclass=\"ConstantTimer\" enabled=\"true\"><stringProp name=\"ConstantTimer.delay\">%d</stringProp></ConstantTimer><hashTree/></hashTree></hashTree></jmeterTestPlan>",
                        delay
                    ).getBytes(StandardCharsets.UTF_8)
                )
            ).pause(),
            Matchers.equalTo(delay)
        );
    }

    @Test
    void rejectsTimersWithDifferentDelays(@TempDir final Path dir) throws IOException {
        final Plan plan = new Plan(
            Files.write(
                dir.resolve("two.jmx"),
                "<jmeterTestPlan><hashTree><ConstantTimer testclass=\"ConstantTimer\" enabled=\"true\"><stringProp name=\"ConstantTimer.delay\">17</stringProp></ConstantTimer><hashTree/><ConstantTimer testclass=\"ConstantTimer\" enabled=\"true\"><stringProp name=\"ConstantTimer.delay\">91</stringProp></ConstantTimer><hashTree/></hashTree></jmeterTestPlan>"
                    .getBytes(StandardCharsets.UTF_8)
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            plan::pause,
            "does not reject a plan whose timers pause for different times"
        );
    }

    @Test
    void describesHttpRequest(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not describe the method and the path of an HTTP request",
            new Plan(
                Files.write(
                    dir.resolve("http.jmx"),
                    "<jmeterTestPlan><hashTree><HTTPSamplerProxy testclass=\"HTTPSamplerProxy\" enabled=\"true\"><stringProp name=\"HTTPSampler.path\">zork/qux.action</stringProp><stringProp name=\"HTTPSampler.method\">PATCH</stringProp></HTTPSamplerProxy><hashTree/></hashTree></jmeterTestPlan>"
                        .getBytes(StandardCharsets.UTF_8)
                )
            ).request(),
            Matchers.equalTo("HTTP \\texttt{PATCH} \\path{/zork/qux.action}")
        );
    }

    @Test
    void countsMethodsOfManyHttpRequests(@TempDir final Path dir) throws IOException {
        final int gets = new Random().nextInt(20) + 1;
        final int posts = new Random().nextInt(20) + 1;
        MatcherAssert.assertThat(
            "does not count the HTTP requests of each method in a plan that sends several of them",
            new Plan(
                Files.write(
                    dir.resolve("клиника.jmx"),
                    String.format(
                        "<jmeterTestPlan><hashTree>%s%s</hashTree></jmeterTestPlan>",
                        String.join(
                            "",
                            Collections.nCopies(
                                gets,
                                "<HTTPSamplerProxy testclass=\"HTTPSamplerProxy\" enabled=\"true\"><stringProp name=\"HTTPSampler.path\">/vets/${vet}</stringProp><stringProp name=\"HTTPSampler.method\">GET</stringProp></HTTPSamplerProxy><hashTree/>"
                            )
                        ),
                        String.join(
                            "",
                            Collections.nCopies(
                                posts,
                                "<HTTPSamplerProxy testclass=\"HTTPSamplerProxy\" enabled=\"true\"><stringProp name=\"HTTPSampler.path\">/owners/new</stringProp><stringProp name=\"HTTPSampler.method\">POST</stringProp></HTTPSamplerProxy><hashTree/>"
                            )
                        )
                    ).getBytes(StandardCharsets.UTF_8)
                )
            ).request(),
            Matchers.equalTo(String.format("HTTP %d \\texttt{GET}, %d \\texttt{POST}", gets, posts))
        );
    }

    @Test
    void describesJdbcStatements(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not describe the statements of JDBC requests",
            new Plan(
                Files.write(
                    dir.resolve("jdbc.jmx"),
                    "<jmeterTestPlan><hashTree><JDBCSampler testclass=\"JDBCSampler\" enabled=\"true\"><stringProp name=\"query\">update T set A=1</stringProp></JDBCSampler><hashTree/><JDBCSampler testclass=\"JDBCSampler\" enabled=\"true\"><stringProp name=\"query\"> DELETE FROM T</stringProp></JDBCSampler><hashTree/></hashTree></jmeterTestPlan>"
                        .getBytes(StandardCharsets.UTF_8)
                )
            ).request(),
            Matchers.equalTo("JDBC \\texttt{UPDATE}, \\texttt{DELETE}")
        );
    }

    @Test
    void describesKafkaProduce(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not describe a Kafka message sent by a Groovy script",
            new Plan(
                Files.write(
                    dir.resolve("kafka.jmx"),
                    "<jmeterTestPlan><hashTree><JSR223Sampler testclass=\"JSR223Sampler\" enabled=\"true\"><stringProp name=\"scriptLanguage\">groovy</stringProp><stringProp name=\"script\">new KafkaProducer(props).send(record)</stringProp></JSR223Sampler><hashTree/></hashTree></jmeterTestPlan>"
                        .getBytes(StandardCharsets.UTF_8)
                )
            ).request(),
            Matchers.equalTo("Kafka \\texttt{Produce}")
        );
    }

    @Test
    void describesStatementsOfPreProcessor(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not describe the statement that a pre-processor runs before each request",
            new Plan(
                Files.write(
                    dir.resolve("pre.jmx"),
                    "<jmeterTestPlan><hashTree><JDBCPreProcessor testclass=\"JDBCPreProcessor\" enabled=\"true\"><stringProp name=\"query\">create table Ж (A INT)</stringProp></JDBCPreProcessor><hashTree/><JDBCSampler testclass=\"JDBCSampler\" enabled=\"true\"><stringProp name=\"query\">SELECT * FROM Ж</stringProp></JDBCSampler><hashTree/></hashTree></jmeterTestPlan>"
                        .getBytes(StandardCharsets.UTF_8)
                )
            ).request(),
            Matchers.equalTo("JDBC \\texttt{SELECT}, each after \\texttt{CREATE}")
        );
    }

    @Test
    void skipsSamplersUnderDisabledGroup(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not skip a sampler whose thread group is disabled",
            new Plan(
                Files.write(
                    dir.resolve("off.jmx"),
                    "<jmeterTestPlan><hashTree><ThreadGroup testclass=\"ThreadGroup\" enabled=\"false\"/><hashTree><JDBCSampler testclass=\"JDBCSampler\" enabled=\"true\"><stringProp name=\"query\">DROP TABLE T</stringProp></JDBCSampler><hashTree/></hashTree><ThreadGroup testclass=\"ThreadGroup\" enabled=\"true\"/><hashTree><JDBCSampler testclass=\"JDBCSampler\" enabled=\"true\"><stringProp name=\"query\">SELECT 1</stringProp></JDBCSampler><hashTree/></hashTree></hashTree></jmeterTestPlan>"
                        .getBytes(StandardCharsets.UTF_8)
                )
            ).request(),
            Matchers.equalTo("JDBC \\texttt{SELECT}")
        );
    }

    @Test
    void rejectsUnknownSampler(@TempDir final Path dir) throws IOException {
        final Plan plan = new Plan(
            Files.write(
                dir.resolve("tcp.jmx"),
                "<jmeterTestPlan><hashTree><TCPSampler testclass=\"TCPSampler\" enabled=\"true\"/><hashTree/></hashTree></jmeterTestPlan>"
                    .getBytes(StandardCharsets.UTF_8)
            )
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            plan::request,
            "does not reject a sampler it cannot describe"
        );
    }
}
