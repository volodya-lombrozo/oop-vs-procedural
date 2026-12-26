package filter.workload;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * A JMeter test plan, read from its JMX file, as far as it tells which requests a program
 * received, from how many threads, and how long each thread paused after a request.
 * An element counts only when it and every element above it in the plan are enabled.
 * A plan that sends several HTTP requests is described by how many of them use each method.
 */
public final class Plan {

    private final Path path;

    public Plan(final Path path) {
        this.path = path;
    }

    public int threads() {
        return this.elements("ThreadGroup").stream()
            .mapToInt(group -> Integer.parseInt(this.property(group, "ThreadGroup.num_threads")))
            .sum();
    }

    public int pause() {
        final List<Integer> delays = this.elements("ConstantTimer").stream()
            .map(timer -> Integer.parseInt(this.property(timer, "ConstantTimer.delay")))
            .distinct()
            .collect(Collectors.toList());
        if (delays.size() != 1) {
            throw new IllegalStateException(
                String.format(
                    "The plan %s pauses for %s milliseconds instead of one fixed time",
                    this.path,
                    delays
                )
            );
        }
        return delays.get(0);
    }

    public String request() {
        final Map<String, List<String>> protocols = new LinkedHashMap<>(0);
        final Map<String, Integer> methods = new LinkedHashMap<>(0);
        this.elements("").stream()
            .filter(sampler -> this.attribute(sampler, "testclass").matches(".*Sampler(Proxy)?"))
            .forEach(
                sampler -> {
                    final String kind = this.attribute(sampler, "testclass");
                    if ("HTTPSamplerProxy".equals(kind)) {
                        methods.merge(this.property(sampler, "HTTPSampler.method"), 1, Integer::sum);
                        protocols.computeIfAbsent("HTTP", key -> new ArrayList<>(1)).add(
                            String.format(
                                "\\texttt{%s} \\path{/%s}",
                                this.property(sampler, "HTTPSampler.method"),
                                this.property(sampler, "HTTPSampler.path").replaceFirst("^/+", "")
                            )
                        );
                    } else if ("JDBCSampler".equals(kind)) {
                        protocols.computeIfAbsent("JDBC", key -> new ArrayList<>(1))
                            .add(this.statement(sampler));
                    } else if ("JSR223Sampler".equals(kind)
                        && this.property(sampler, "script").contains("KafkaProducer")) {
                        protocols.computeIfAbsent("Kafka", key -> new ArrayList<>(1))
                            .add("\\texttt{Produce}");
                    } else {
                        throw new IllegalStateException(
                            String.format("The plan %s holds a sampler %s that we cannot describe", this.path, kind)
                        );
                    }
                }
            );
        if (protocols.getOrDefault("HTTP", Collections.emptyList()).size() > 1) {
            protocols.put(
                "HTTP",
                methods.entrySet().stream()
                    .map(entry -> String.format(Locale.ROOT, "%d \\texttt{%s}", entry.getValue(), entry.getKey()))
                    .collect(Collectors.toList())
            );
        }
        final List<String> before = this.elements("JDBCPreProcessor").stream()
            .map(this::statement)
            .collect(Collectors.toList());
        if (!before.isEmpty()) {
            protocols.computeIfAbsent("JDBC", key -> new ArrayList<>(1)).add(String.format("each after %s", String.join(", ", before)));
        }
        if (protocols.isEmpty()) {
            throw new IllegalStateException(String.format("The plan %s sends no requests", this.path));
        }
        return protocols.entrySet().stream()
            .map(entry -> String.format("%s %s", entry.getKey(), String.join(", ", entry.getValue())))
            .collect(Collectors.joining("; "));
    }

    private List<Node> elements(final String testclass) {
        final NodeList all;
        try {
            all = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(this.path.toFile())
                .getElementsByTagName("*");
        } catch (final ParserConfigurationException | SAXException | IOException ex) {
            throw new IllegalStateException(String.format("Cannot read the plan %s", this.path), ex);
        }
        return IntStream.range(0, all.getLength())
            .mapToObj(all::item)
            .filter(node -> !this.attribute(node, "testclass").isEmpty())
            .filter(node -> testclass.isEmpty() || testclass.equals(this.attribute(node, "testclass")))
            .filter(this::active)
            .collect(Collectors.toList());
    }

    private boolean active(final Node node) {
        boolean active = !"false".equals(this.attribute(node, "enabled"));
        Node owner = node.getParentNode().getPreviousSibling();
        while (active && owner != null) {
            if (owner.getNodeType() == Node.ELEMENT_NODE) {
                active = !"false".equals(this.attribute(owner, "enabled"));
                owner = owner.getParentNode().getPreviousSibling();
            } else {
                owner = owner.getPreviousSibling();
            }
        }
        return active;
    }

    private String attribute(final Node node, final String name) {
        final Node attribute = node.getAttributes().getNamedItem(name);
        if (attribute == null) {
            return "";
        }
        return attribute.getNodeValue();
    }

    private String statement(final Node node) {
        return String.format(
            "\\texttt{%s}",
            this.property(node, "query").trim().split("\\s+")[0].toUpperCase(Locale.ROOT)
        );
    }

    private String property(final Node node, final String name) {
        final NodeList children = node.getChildNodes();
        return IntStream.range(0, children.getLength())
            .mapToObj(children::item)
            .filter(child -> "stringProp".equals(child.getNodeName()))
            .filter(child -> name.equals(this.attribute(child, "name")))
            .map(Node::getTextContent)
            .findFirst()
            .orElseThrow(
                () -> new IllegalStateException(
                    String.format("The plan %s has no property %s", this.path, name)
                )
            );
    }
}
