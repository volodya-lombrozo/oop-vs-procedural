package filter.maven;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class MavenGroupsTest {

    @Test
    void yieldsJarsOfEveryGroup(@TempDir final Path dir) throws IOException {
        final Map<String, String> poms = new HashMap<>(0);
        poms.put("ab.cd:крона:3.1.4", "");
        poms.put("ab.ef:корень:3.1.4", "");
        try (FakeCentral central = new FakeCentral(poms)) {
            central.start();
            MatcherAssert.assertThat(
                "does not yield the JARs of every group",
                StreamSupport.stream(
                    new MavenGroups(
                        new MavenJars(new Maven(central.uri(), dir), "ab.cd", "3.1.4", "крона"),
                        new MavenJars(new Maven(central.uri(), dir), "ab.ef", "3.1.4", "корень")
                    ).spliterator(),
                    false
                ).map(path -> path.getFileName().toString()).collect(Collectors.toList()),
                Matchers.contains("крона-3.1.4.jar", "корень-3.1.4.jar")
            );
        }
    }

    @Test
    void yieldsDependenciesOfEveryGroup(@TempDir final Path dir) throws IOException {
        final Map<String, String> poms = new HashMap<>(0);
        poms.put(
            "ab.cd:tree:3.1.4",
            "<dependencies><dependency><groupId>ef.gh</groupId><artifactId>root</artifactId><version>2</version></dependency></dependencies>"
        );
        poms.put(
            "ab.ef:bush:3.1.4",
            "<dependencies><dependency><groupId>ef.gh</groupId><artifactId>soil</artifactId><version>7</version></dependency></dependencies>"
        );
        poms.put("ef.gh:root:2", "");
        poms.put("ef.gh:soil:7", "");
        try (FakeCentral central = new FakeCentral(poms)) {
            central.start();
            MatcherAssert.assertThat(
                "does not yield the JARs that the artifacts of every group depend on",
                StreamSupport.stream(
                    new MavenGroups(
                        new MavenJars(new Maven(central.uri(), dir), "ab.cd", "3.1.4", "tree"),
                        new MavenJars(new Maven(central.uri(), dir), "ab.ef", "3.1.4", "bush")
                    ).dependencies().spliterator(),
                    false
                ).map(path -> path.getFileName().toString()).collect(Collectors.toList()),
                Matchers.contains("root-2.jar", "soil-7.jar")
            );
        }
    }
}
