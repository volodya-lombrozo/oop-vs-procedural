package profiling;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPathFactory;
import javax.xml.xpath.XPathNodes;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Node;

final class PlansTest {

    @Test
    void limitsWaitForConnectionInEveryHttpSampler() throws Exception {
        MatcherAssert.assertThat(
            "Some HTTP samplers dont give up on a connection after five seconds",
            PlansTest.samplers(
                "//HTTPSamplerProxy[not(stringProp[@name='HTTPSampler.connect_timeout']='5000')]"
            ),
            Matchers.empty()
        );
    }

    @Test
    void limitsWaitForResponseInEveryHttpSampler() throws Exception {
        MatcherAssert.assertThat(
            "Some HTTP samplers dont give up on a response after thirty seconds",
            PlansTest.samplers(
                "//HTTPSamplerProxy[not(stringProp[@name='HTTPSampler.response_timeout']='30000')]"
            ),
            Matchers.empty()
        );
    }

    @Test
    void sendsNoQueryTimeoutToServerInEveryJdbcSampler() throws Exception {
        MatcherAssert.assertThat(
            "Some JDBC samplers send a query timeout to the server, which then does work that the load does not ask for",
            PlansTest.samplers("//JDBCSampler[normalize-space(stringProp[@name='queryTimeout'])]"),
            Matchers.empty()
        );
    }

    @Test
    void failsEveryJdbcSampleThatOutlastsLimit() throws Exception {
        MatcherAssert.assertThat(
            "Some JDBC samplers dont fail a sample that took more than thirty seconds",
            PlansTest.samplers(
                "//JDBCSampler[not(following-sibling::hashTree[1]/DurationAssertion[@enabled='true'][stringProp[@name='DurationAssertion.duration']='30000'])]"
            ),
            Matchers.empty()
        );
    }

    @Test
    void limitsWaitForMetadataInEveryScriptedSampler() throws Exception {
        MatcherAssert.assertThat(
            "Some scripted samplers dont give up on the metadata of the broker after thirty seconds",
            PlansTest.samplers(
                "//JSR223Sampler[not(contains(stringProp[@name='script'], \"props.put('max.block.ms', '30000')\"))]"
            ),
            Matchers.empty()
        );
    }

    @Test
    void limitsWaitForAnswerInEveryScriptedSampler() throws Exception {
        MatcherAssert.assertThat(
            "Some scripted samplers dont give up on the answer of the broker after thirty seconds",
            PlansTest.samplers(
                "//JSR223Sampler[not(contains(stringProp[@name='script'], 'def deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30L)'))]"
            ),
            Matchers.empty()
        );
    }

    @Test
    void spendsOneLimitOnMetadataAndAnswerInEveryScriptedSampler() throws Exception {
        MatcherAssert.assertThat(
            "Some scripted samplers dont wait for the answer of the broker only as long as the wait for its metadata left of the limit",
            PlansTest.samplers(
                "//JSR223Sampler[not(contains(stringProp[@name='script'], '.get(deadline - System.nanoTime(), TimeUnit.NANOSECONDS)'))]"
            ),
            Matchers.empty()
        );
    }

    @Test
    void holdsNoSamplerOfKindWithoutRuleForItsTimeout() throws Exception {
        MatcherAssert.assertThat(
            "Some samplers are of a kind that no test checks for a timeout",
            PlansTest.samplers(
                "//*[contains(local-name(), 'Sampler')][not(self::HTTPSamplerProxy or self::JDBCSampler or self::JSR223Sampler)]"
            ),
            Matchers.empty()
        );
    }

    @Test
    void findsSamplersInPlans() throws Exception {
        MatcherAssert.assertThat(
            "The plans hold no samplers, so no test here checks anything",
            PlansTest.samplers("//*[contains(local-name(), 'Sampler')]"),
            Matchers.hasSize(Matchers.greaterThan(8))
        );
    }

    private static List<String> samplers(final String query) throws Exception {
        final List<Path> plans;
        try (Stream<Path> files = Files.walk(Paths.get("src/main/profiling"))) {
            plans = files.filter(file -> file.toString().endsWith(".jmx")).sorted().collect(Collectors.toList());
        }
        final List<String> found = new ArrayList<>(0);
        for (final Path plan : plans) {
            final XPathNodes nodes = XPathFactory.newInstance().newXPath().evaluateExpression(
                query,
                DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(plan.toFile()),
                XPathNodes.class
            );
            for (final Node node : nodes) {
                found.add(
                    String.format(
                        "%s in %s",
                        node.getAttributes().getNamedItem("testname").getNodeValue(),
                        plan.getFileName()
                    )
                );
            }
        }
        return found;
    }
}
