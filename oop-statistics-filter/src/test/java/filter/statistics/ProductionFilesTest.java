package filter.statistics;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class ProductionFilesTest {

    @Test
    void walksFilesInOrderOfTheirPaths(@TempDir final Path dir) throws IOException {
        final List<Path> written = new ArrayList<>(0);
        for (int idx = ThreadLocalRandom.current().nextInt(40, 90); idx > 0; --idx) {
            written.add(
                Files.createFile(
                    Files.createDirectories(dir.resolve(UUID.randomUUID().toString().substring(0, 5)))
                        .resolve(String.format("Ж%s.java", UUID.randomUUID()))
                )
            );
        }
        final List<Path> walked = new ArrayList<>(0);
        new ProductionFiles(dir).forEach(walked::add);
        MatcherAssert.assertThat(
            "does not walk the source files in the order of their paths",
            walked,
            Matchers.equalTo(written.stream().sorted().collect(Collectors.toList()))
        );
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "log4j-perf", "http-server-tck", "spring-boot-docs", "framework-docs", "buildSrc", "documentation",
            "local-build-plugins", "performance", "tck-runner", "samples", "log4j-samples",
            "log4j-spring-cloud-config-samples", "dropwizard-e2e", "generator", "src/tools/org/h2/build",
            "src/tools/org/h2/jcr", "src/jcstress", "metrics-jcstress", "apps/showcase", "apps/rest-showcase",
            "java/build", "ci/images/releasescripts", "webapps/docs"
        }
    )
    void skipsModuleThatHoldsNoProductionCode(final String module, @TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ж%s/%s/src/main/java/org/ǅ", UUID.randomUUID(), module))
            ).resolve(String.format("Ф%s.java", UUID.randomUUID().toString().substring(0, 6)))
        );
        MatcherAssert.assertThat(
            String.format("keeps a file of the module '%s', which holds no production code", module),
            new ProductionFiles(dir),
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"src/tools/org/h2/build", "src/tools/org/h2/jcr", "java/build", "webapps/docs"})
    void skipsDirectoryThatHoldsNoProductionCodeWithoutSourceRoot(final String path, @TempDir final Path dir)
        throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ꙩ%s/%s/org/ǉ", UUID.randomUUID(), path))
            ).resolve(String.format("Ꙟ%s.java", UUID.randomUUID().toString().substring(0, 7)))
        );
        MatcherAssert.assertThat(
            String.format("keeps a file under '%s' in a tree without a source root, which holds no production code", path),
            new ProductionFiles(dir),
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @Test
    void keepsExperimentalCodeOfToolsInTreeWithoutSourceRoot(@TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ꙮ%s/src/tools/org/h2/dev/ǋ", UUID.randomUUID()))
            ).resolve(String.format("Ꙓ%s.java", UUID.randomUUID().toString().substring(0, 5)))
        );
        MatcherAssert.assertThat(
            "drops experimental code under 'src/tools/org/h2/dev', as if it were build logic",
            new ProductionFiles(dir),
            Matchers.hasItem(file)
        );
    }

    @Test
    void keepsPackageNamedGeneratorUnderSourceRoot(@TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ǆ%s/src/main/java/org/x/generator", UUID.randomUUID()))
            ).resolve(String.format("Ꙑ%s.java", UUID.randomUUID().toString().substring(0, 6)))
        );
        MatcherAssert.assertThat(
            "drops a package named 'generator' under the source root, as if it were the module of build logic",
            new ProductionFiles(dir),
            Matchers.hasItem(file)
        );
    }

    @Test
    void keepsModuleWhoseNameOnlyStartsWithThatOfOneWithoutProductionCode(@TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("spring-boot-docs-ǆ%s/src/main/java/org/x", UUID.randomUUID()))
            ).resolve(String.format("Ꙋ%s.java", UUID.randomUUID().toString().substring(0, 8)))
        );
        MatcherAssert.assertThat(
            "drops a file of a module whose name only starts with that of a module that holds no production code",
            new ProductionFiles(dir),
            Matchers.hasItem(file)
        );
    }

    @Test
    void keepsPackageNamedAfterExamplesUnderSourceRoot(@TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("Ж%s/src/main/java/org/x/examples", UUID.randomUUID()))
            ).resolve(String.format("ﬀ%s.java", UUID.randomUUID().toString().substring(0, 7)))
        );
        MatcherAssert.assertThat(
            "drops a package named after examples under the source root",
            new ProductionFiles(dir),
            Matchers.hasItem(file)
        );
    }

    @Test
    void skipsModuleNamedAfterExamples(@TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ж%s-examples/src/main/java/org/x", UUID.randomUUID()))
            ).resolve(String.format("Ǆ%s.java", UUID.randomUUID().toString().substring(0, 6)))
        );
        MatcherAssert.assertThat(
            "keeps a file of a module named after examples",
            new ProductionFiles(dir),
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @Test
    void skipsTestSourceSet(@TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ф%s/src/test/java/org/x", UUID.randomUUID()))
            ).resolve(String.format("Ꙩ%s.java", UUID.randomUUID().toString().substring(0, 9)))
        );
        MatcherAssert.assertThat(
            "keeps a file of the test source set",
            new ProductionFiles(dir),
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @Test
    void skipsExamplesWithoutSourceRoot(@TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("Ψ%s/examples/lf5", UUID.randomUUID()))
            ).resolve(String.format("ŋ%s.java", UUID.randomUUID().toString().substring(0, 8)))
        );
        MatcherAssert.assertThat(
            "keeps a file under examples in a tree without a source root",
            new ProductionFiles(dir),
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @Test
    void skipsModuleThatTheCallerNames(@TempDir final Path dir) throws IOException {
        final String module = String.format("ꙮ%s", UUID.randomUUID().toString().substring(0, 7));
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("%s/src/main/java/org/ǈ", module))
            ).resolve(String.format("Ꚙ%s.java", UUID.randomUUID().toString().substring(0, 5)))
        );
        MatcherAssert.assertThat(
            String.format("keeps a file of the module '%s', which the caller names as holding no production code", module),
            new ProductionFiles(dir, UUID.randomUUID().toString(), module),
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @Test
    void keepsPackageWhoseNameMatchesSkippedModule(@TempDir final Path dir) throws IOException {
        final String module = String.format("ǋ%s", UUID.randomUUID().toString().substring(0, 6));
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ж%s/src/main/java/org/%s", UUID.randomUUID(), module))
            ).resolve(String.format("Ꙃ%s.java", UUID.randomUUID().toString().substring(0, 8)))
        );
        MatcherAssert.assertThat(
            String.format("drops a package named '%s' under the source root, as if it were a module", module),
            new ProductionFiles(dir, module),
            Matchers.hasItem(file)
        );
    }

    @Test
    void skipsSourceSetOfIntegrationTests(@TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ж%s/src/it/ꙋ%s/src/main/java/org/x", UUID.randomUUID(), UUID.randomUUID()))
            ).resolve(String.format("Ǳ%s.java", UUID.randomUUID().toString().substring(0, 7)))
        );
        MatcherAssert.assertThat(
            "keeps a file of a fixture in the source set of integration tests",
            new ProductionFiles(dir),
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @Test
    void keepsModuleNamedIt(@TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ф%s/it/src/main/java/org/x", UUID.randomUUID()))
            ).resolve(String.format("Ꝏ%s.java", UUID.randomUUID().toString().substring(0, 6)))
        );
        MatcherAssert.assertThat(
            "drops a file of a module named 'it', as if it were the source set of integration tests",
            new ProductionFiles(dir),
            Matchers.hasItem(file)
        );
    }

    @Test
    void skipsRunOfDirectoriesThatTheCallerNames(@TempDir final Path dir) throws IOException {
        final String first = String.format("ǲ%s", UUID.randomUUID().toString().substring(0, 4));
        final String second = String.format("ꙁ%s", UUID.randomUUID().toString().substring(0, 9));
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("Ж%s/%s/%s/ǻ/src/main/java/org/x", UUID.randomUUID(), first, second))
            ).resolve(String.format("Ꙥ%s.java", UUID.randomUUID().toString().substring(0, 8)))
        );
        MatcherAssert.assertThat(
            String.format("keeps a file under '%s/%s', which the caller names as a run of directories", first, second),
            new ProductionFiles(dir, String.format("%s/%s", first, second)),
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @Test
    void keepsDirectoriesOfRunThatStandApart(@TempDir final Path dir) throws IOException {
        final String first = String.format("ǰ%s", UUID.randomUUID().toString().substring(0, 6));
        final String second = String.format("Ꙭ%s", UUID.randomUUID().toString().substring(0, 5));
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("%s/ф%s/%s/src/main/java/org/x", first, UUID.randomUUID(), second))
            ).resolve(String.format("ǽ%s.java", UUID.randomUUID().toString().substring(0, 7)))
        );
        MatcherAssert.assertThat(
            String.format("drops a file whose directories hold '%s' and '%s' apart, as if they were a run", first, second),
            new ProductionFiles(dir, String.format("%s/%s", first, second)),
            Matchers.hasItem(file)
        );
    }

    @Test
    void skipsModuleThatTheCallerNamesAboveLastSourceRoot(@TempDir final Path dir) throws IOException {
        final String module = String.format("Ꚛ%s", UUID.randomUUID().toString().substring(0, 8));
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ж%s/src/main/java/%s/src/main/java/org/x", UUID.randomUUID(), module))
            ).resolve(String.format("Ꙙ%s.java", UUID.randomUUID().toString().substring(0, 6)))
        );
        MatcherAssert.assertThat(
            String.format("keeps a file of the module '%s' between two source roots, which the caller names", module),
            new ProductionFiles(dir, module),
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"examples", "docoverride"})
    void skipsTopLevelPackageOfDocumentationSnippets(final String pkg, @TempDir final Path dir) throws IOException {
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ж%s/src/main/java/%s/ǅ%s", UUID.randomUUID(), pkg, UUID.randomUUID()))
            ).resolve(String.format("Ꙩ%s.java", UUID.randomUUID().toString().substring(0, 7)))
        );
        MatcherAssert.assertThat(
            String.format("keeps a file of the top-level package '%s', which holds documentation snippets", pkg),
            new ProductionFiles(dir),
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @Test
    void skipsTopLevelPackageThatTheCallerNames(@TempDir final Path dir) throws IOException {
        final String pkg = String.format("ꙭ%s", UUID.randomUUID().toString().substring(0, 6));
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ж%s/src/main/java/%s", UUID.randomUUID(), pkg))
            ).resolve(String.format("Ǆ%s.java", UUID.randomUUID().toString().substring(0, 9)))
        );
        MatcherAssert.assertThat(
            String.format("keeps a file of the top-level package '%s', which the caller names", pkg),
            new ProductionFiles(dir, Collections.emptyList(), Collections.singletonList(pkg)),
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @Test
    void skipsTopLevelPackageAfterTheCallerClearsItsList(@TempDir final Path dir) throws IOException {
        final String pkg = String.format("ꚙ%s", UUID.randomUUID().toString().substring(0, 8));
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ѯ%s/src/main/java/%s", UUID.randomUUID(), pkg))
            ).resolve(String.format("Ꙃ%s.java", UUID.randomUUID().toString().substring(0, 4)))
        );
        final List<String> packages = new ArrayList<>(Collections.singletonList(pkg));
        final ProductionFiles files = new ProductionFiles(dir, new ArrayList<>(0), packages);
        packages.clear();
        MatcherAssert.assertThat(
            String.format("keeps a file of the top-level package '%s' once the caller clears its list", pkg),
            files,
            Matchers.not(Matchers.hasItem(file))
        );
    }

    @Test
    void keepsDeeperPackageNamedAfterSkippedTopLevelPackage(@TempDir final Path dir) throws IOException {
        final String pkg = String.format("Ꙟ%s", UUID.randomUUID().toString().substring(0, 5));
        final Path file = Files.createFile(
            Files.createDirectories(
                dir.resolve(String.format("ф%s/src/main/java/io/%s", UUID.randomUUID(), pkg))
            ).resolve(String.format("ǩ%s.java", UUID.randomUUID().toString().substring(0, 8)))
        );
        MatcherAssert.assertThat(
            String.format("drops a file of the package 'io.%s', as if it were the top-level package '%s'", pkg, pkg),
            new ProductionFiles(dir, Collections.emptyList(), Collections.singletonList(pkg)),
            Matchers.hasItem(file)
        );
    }
}
