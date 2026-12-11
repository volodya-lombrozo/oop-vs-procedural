package filter.statistics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class StatisticsDeclarationsTest {

    @Test
    void countsStaticMethodsOfLibraryPackage(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 40);
        Files.write(
            Files.createDirectories(dir.resolve("core/src/main/java/ru/žuk")).resolve("Ёж.java"),
            String.format(
                "package ru.žuk;%nfinal class Ёж {%n%s int size() { return 1; } }%n",
                IntStream.range(0, total)
                    .mapToObj(i -> String.format("static int s%d() { return %d; }%n", i, i))
                    .collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count every static method that the library declares",
            new StatisticsDeclarations(dir, "ru.žuk").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Static Methods=%d", total))
        );
    }

    @Test
    void countsPrivateInstanceMethodsApart(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 40);
        Files.write(
            Files.createDirectories(dir.resolve("src/qx/vy")).resolve("Wand.java"),
            String.format(
                "package qx.vy;%nclass Wand {%n%s public void open() {} }%n",
                IntStream.range(0, total)
                    .mapToObj(i -> String.format("private long p%d() { return %dL; }%n", i, i))
                    .collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count private instance methods apart from other instance methods",
            new StatisticsDeclarations(dir, "qx").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Instance Private Methods=%d", total))
        );
    }

    @Test
    void countsDeclaredConstructors(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("lib/org/kel")).resolve("Pair.java"),
            String.join(
                "\n",
                "package org.kel;",
                "final class Pair {",
                "  private final int a;",
                "  Pair() { this(7); }",
                "  Pair(final int a) { this.a = a; }",
                "  final class Inner { Inner(String z) {} }",
                "}"
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count the constructors of nested classes too",
            new StatisticsDeclarations(dir, "org.kel").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Constructors=3")
        );
    }

    @Test
    void skipsSourcesInTestDirectories(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("pt/src/testFixtures/java/io/pt")).resolve("Mock.java"),
            "package io.pt; class Mock { static void a() {} static void b() {} }"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not skip the sources that live in a test directory",
            new StatisticsDeclarations(dir, "io.pt").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Static Methods=0")
        );
    }

    @Test
    void skipsSourcesInBenchmarkDirectories(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("jmh-benchmarks/io/pt")).resolve("Speed.java"),
            "package io.pt; class Speed { void run() {} }".getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not skip the sources that live in a benchmark directory",
            new StatisticsDeclarations(dir, "io.pt").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Instance Other Methods=0")
        );
    }

    @Test
    void skipsPackagesThatOnlySharePrefix(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("java/org/hux")).resolve("Check.java"),
            "package org.huxTesting; class Check { static void z() {} }"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not skip a package whose name only starts with the library package",
            new StatisticsDeclarations(dir, "org.hux").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Static Methods=0")
        );
    }

    @Test
    void countsMethodsOfClassClaimedByItsOwnName(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 40);
        Files.write(
            Files.createDirectories(dir.resolve("core/src/main/java/org/ørn")).resolve("Vex.java"),
            String.format(
                "package org.ørn;%npublic class Vex {%n%s}%n",
                IntStream.range(0, total)
                    .mapToObj(i -> String.format("static int s%d() { return %d; }%n", i, i))
                    .collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count the methods of a class that the library claims by its own name",
            new StatisticsDeclarations(dir, "org.ørn.dialect", "org.ørn.Vex").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Static Methods=%d", total))
        );
    }

    @Test
    void countsMethodsOfClassesNestedInClaimedClass(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/org/ørn")).resolve("Vex.java"),
            String.join(
                "\n",
                "package org.ørn;",
                "public class Vex {",
                "  void a() {}",
                "  static class Inner { void b() {} }",
                "  Runnable c() { return new Runnable() { public void run() {} }; }",
                "}"
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count the methods of the classes nested in a class that the library claims",
            new StatisticsDeclarations(dir, "org.ørn.Vex").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Instance Other Methods=4")
        );
    }

    @Test
    void skipsSiblingsOfClaimedClass(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/org/ørn")).resolve("Vex.java"),
            "package org.ørn; public class Vex { private void a() {} }".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("src/main/java/org/ørn/VexTwin.java"),
            "package org.ørn; public class VexTwin { private void b() {} private void c() {} }"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not skip a class that only shares a package with a class that the library claims",
            new StatisticsDeclarations(dir, "org.ørn.Vex").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Instance Private Methods=1")
        );
    }

    @Test
    void skipsUnclaimedClassInFileOfClaimedClass(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/org/ørn")).resolve("Vex.java"),
            "package org.ørn; public class Vex { Vex() {} } class Aux { Aux() {} Aux(int x) {} }"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not skip a class that only shares a source file with a class that the library claims",
            new StatisticsDeclarations(dir, "org.ørn.Vex").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Constructors=1")
        );
    }

    @Test
    void countsFilesThatDoNotParse(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("m/b")).resolve("Bad.java"),
            "package m.b; class Bad { void ( }".getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count the source files that the parser rejects",
            new StatisticsDeclarations(dir, "m.b").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Unparsed Files=1")
        );
    }

    @Test
    void parsesOldSourcesThatNameVariablesAfterNewKeywords(@TempDir final Path dir)
        throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("java/org/ťa")).resolve("Loader.java"),
            "package org.ťa; class Loader { static boolean f() { boolean sealed = true; int permits = 2; return sealed; } }"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not parse a source that names its variables after keywords of later Java",
            new StatisticsDeclarations(dir, "org.ťa").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Static Methods=1")
        );
    }

    @Test
    void givesShareOfStaticMethods(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("w")).resolve("Ω.java"),
            "package w.q; class Ω { Ω() {} static int a() { return 0; } int b() { return 1; } private int c() { return 2; } }"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not give the share of static methods among all declarations",
            new StatisticsDeclarations(dir, "w.q").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Static Methods, %=25.0000")
        );
    }
}
