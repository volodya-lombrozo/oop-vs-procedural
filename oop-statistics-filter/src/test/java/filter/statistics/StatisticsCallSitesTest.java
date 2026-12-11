package filter.statistics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class StatisticsCallSitesTest {

    @Test
    void countsCallsToStaticMethodsOfLibrary(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 30);
        Files.write(
            Files.createDirectories(dir.resolve("core/src/main/java/ru/žuk")).resolve("Ёж.java"),
            String.format(
                "package ru.žuk;%nfinal class Ёж {%nstatic int one() { return 1; }%nint sum() { return 0%s; } }%n",
                IntStream.range(0, total).mapToObj(i -> " + Ёж.one()").collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count every call site of a static method that the library declares",
            new StatisticsCallSites(dir, "ru.žuk").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Static Methods=%d", total))
        );
    }

    @Test
    void countsCallsToPrivateInstanceMethodsApart(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 30);
        Files.write(
            Files.createDirectories(dir.resolve("src/qx/vy")).resolve("Wand.java"),
            String.format(
                "package qx.vy;%nclass Wand {%nprivate long p() { return 3L; }%npublic long open() { return 0L%s; } }%n",
                IntStream.range(0, total).mapToObj(i -> " + this.p()").collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count call sites of private instance methods apart from other instance methods",
            new StatisticsCallSites(dir, "qx").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Instance Private Methods=%d", total))
        );
    }

    @Test
    void countsCallsToOtherInstanceMethods(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("lib/org/kel")).resolve("Pair.java"),
            String.join(
                "\n",
                "package org.kel;",
                "interface Pair {",
                "  int left();",
                "  default int twice() { return this.left() + left(); }",
                "}"
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count call sites of interface methods as other instance methods",
            new StatisticsCallSites(dir, "org.kel").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Instance Other Methods=2")
        );
    }

    @Test
    void countsObjectCreationsAsConstructors(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("main/io/vok")).resolve("Ring.java"),
            String.join(
                "\n",
                "package io.vok;",
                "final class Ring {",
                "  Ring next() { return new Ring(); }",
                "  Object copy() { return new Ring().next(); }",
                "  Object list() { return new java.util.ArrayList<String>(); }",
                "}"
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count the creations of library objects as calls to constructors",
            new StatisticsCallSites(dir, "io.vok").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Constructors=2")
        );
    }

    @Test
    void countsCallsToJdkAsOutside(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 30);
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/ab")).resolve("Lim.java"),
            String.format(
                "package ab;%nfinal class Lim {%nint top(int x) { return 0%s; } }%n",
                IntStream.range(0, total).mapToObj(i -> " + Math.max(x, 4)").collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count call sites of the JDK as calls outside of the library",
            new StatisticsCallSites(dir, "ab").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Outside Calls=%d", total))
        );
    }

    @Test
    void countsCallsOfUnknownTypesAsUnresolved(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 30);
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/ab")).resolve("Ext.java"),
            String.format(
                "package ab;%nimport com.nowhere.Gone;%nfinal class Ext {%nvoid run() {%n%s} }%n",
                IntStream.range(0, total).mapToObj(i -> "Gone.go();\n").collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count the calls that the solver cannot resolve",
            new StatisticsCallSites(dir, "ab").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Unresolved Calls=%d", total))
        );
    }

    @Test
    void resolvesCallsIntoAnotherModule(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("util/src/main/java/org/eh/util")).resolve("Bits.java"),
            "package org.eh.util;\npublic final class Bits { public static int zero() { return 0; } }\n"
                .getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            Files.createDirectories(dir.resolve("core/src/main/java/org/eh/core")).resolve("Use.java"),
            "package org.eh.core;\nimport org.eh.util.Bits;\nfinal class Use { int z() { return Bits.zero(); } }\n"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not resolve a static call into another module of the same sources",
            new StatisticsCallSites(dir, "org.eh").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Static Methods=1")
        );
    }

    @Test
    void skipsCallsOutsideOfLibraryPackages(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("src/zz/lib")).resolve("Fn.java"),
            "package zz.lib;\npublic final class Fn { public static int id(int x) { return x; } }\n"
                .getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            Files.createDirectories(dir.resolve("src/zz/app")).resolve("Main.java"),
            "package zz.app;\nfinal class Main { int r() { return zz.lib.Fn.id(5) + zz.lib.Fn.id(6); } }\n"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "counts call sites in sources that do not belong to the packages of the library",
            new StatisticsCallSites(dir, "zz.lib").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Static Methods=0")
        );
    }

    @Test
    void countsCallsWrittenInClassClaimedByItsOwnName(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 30);
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/org/ørn/util")).resolve("Bits.java"),
            "package org.ørn.util;\npublic final class Bits { public static int one() { return 1; } }\n"
                .getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("src/main/java/org/ørn/Vex.java"),
            String.format(
                "package org.ørn;%nimport org.ørn.util.Bits;%npublic class Vex {%nint sum() { return 0%s; } }%n",
                IntStream.range(0, total).mapToObj(i -> " + Bits.one()").collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count the call sites written in a class that the library claims by its own name",
            new StatisticsCallSites(dir, "org.ørn.util", "org.ørn.Vex").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Static Methods=%d", total))
        );
    }

    @Test
    void countsCallsThatReachClassClaimedByItsOwnName(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 30);
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/org/ørn/util")).resolve("Bits.java"),
            String.format(
                "package org.ørn.util;%nimport org.ørn.Vex;%nfinal class Bits {%nint sum(Vex vex) { return 0%s; } }%n",
                IntStream.range(0, total).mapToObj(i -> " + vex.size()").collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("src/main/java/org/ørn/Vex.java"),
            "package org.ørn;\npublic class Vex { public int size() { return 3; } }\n"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count the call sites that reach a class that the library claims by its own name",
            new StatisticsCallSites(dir, "org.ørn.util", "org.ørn.Vex").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Instance Other Methods=%d", total))
        );
    }

    @Test
    void countsCallsThatReachClassNestedInClaimedClass(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/org/ørn")).resolve("Vex.java"),
            String.join(
                "\n",
                "package org.ørn;",
                "public class Vex {",
                "  static final class Slot { Slot() {} }",
                "  Object one() { return new Slot(); }",
                "  Object two() { return new Vex.Slot(); }",
                "}"
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count the call sites that reach a class nested in a class that the library claims",
            new StatisticsCallSites(dir, "org.ørn.Vex").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Constructors=2")
        );
    }

    @Test
    void countsCallsFromClaimedClassToItsSiblingAsOutside(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 30);
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/org/ørn")).resolve("VexTwin.java"),
            "package org.ørn;\npublic final class VexTwin { public static int one() { return 1; } }\n"
                .getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("src/main/java/org/ørn/Vex.java"),
            String.format(
                "package org.ørn;%npublic class Vex {%nint sum() { return 0%s; } }%n",
                IntStream.range(0, total).mapToObj(i -> " + VexTwin.one()").collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count as outside the call sites that reach a class that the library does not claim",
            new StatisticsCallSites(dir, "org.ørn.Vex").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Outside Calls=%d", total))
        );
    }

    @Test
    void skipsCallsWrittenInSiblingOfClaimedClass(@TempDir final Path dir) throws IOException {
        final int inside = ThreadLocalRandom.current().nextInt(1, 30);
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/org/ørn")).resolve("Vex.java"),
            String.format(
                "package org.ørn;%npublic class Vex {%npublic static int one() { return 1; }%nint sum() { return 0%s; } }%n",
                IntStream.range(0, inside).mapToObj(i -> " + Vex.one()").collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("src/main/java/org/ørn/VexTwin.java"),
            String.format(
                "package org.ørn;%nfinal class VexTwin {%nint sum() { return 0%s; } }%n",
                IntStream.range(0, ThreadLocalRandom.current().nextInt(1, 30))
                    .mapToObj(i -> " + Vex.one()")
                    .collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "counts the call sites written in a class that only shares a package with a claimed class",
            new StatisticsCallSites(dir, "org.ørn.Vex").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Static Methods=%d", inside))
        );
    }

    @Test
    void skipsCallsWrittenInUnclaimedClassInFileOfClaimedClass(@TempDir final Path dir) throws IOException {
        final int inside = ThreadLocalRandom.current().nextInt(1, 30);
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/org/ørn")).resolve("Vex.java"),
            String.format(
                String.join(
                    "%n",
                    "package org.ørn;",
                    "public class Vex {",
                    "public static int one() { return 1; }",
                    "int sum() { return 0%s; } }",
                    "class Aux {",
                    "int sum() { return 0%s; } }"
                ),
                IntStream.range(0, inside).mapToObj(i -> " + Vex.one()").collect(Collectors.joining()),
                IntStream.range(0, ThreadLocalRandom.current().nextInt(1, 30))
                    .mapToObj(i -> " + Vex.one()")
                    .collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "counts the call sites written in a class that only shares a source file with a claimed class",
            new StatisticsCallSites(dir, "org.ørn.Vex").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Static Methods=%d", inside))
        );
    }

    @Test
    void skipsCallsInTestDirectories(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/kq")).resolve("Fn.java"),
            "package kq;\npublic final class Fn { public static int id(int x) { return x; } }\n"
                .getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            Files.createDirectories(dir.resolve("src/test/java/kq")).resolve("FnTest.java"),
            "package kq;\nfinal class FnTest { int r() { return Fn.id(1) + Fn.id(2); } }\n"
                .getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "counts call sites in test sources, which are not production code",
            new StatisticsCallSites(dir, "kq").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Static Methods=0")
        );
    }

    @Test
    void printsShareOfStaticCallSitesInLibrary(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/mu")).resolve("Fn.java"),
            String.join(
                "\n",
                "package mu;",
                "final class Fn {",
                "  static int id(int x) { return x; }",
                "  int go() { return Fn.id(1) + this.go() + this.go() + this.go() + Math.abs(2); }",
                "}"
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not divide static call sites by all call sites that reach the library",
            new StatisticsCallSites(dir, "mu").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Static Methods, %=25.0000")
        );
    }

    @Test
    void printsShareOfUnresolvedCallSites(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/mu")).resolve("Fn.java"),
            String.join(
                "\n",
                "package mu;",
                "final class Fn {",
                "  static int id(int x) { return x; }",
                "  int go() { return Fn.id(1) + Math.abs(2) + nope.Gone.go() + this.go(); }",
                "}"
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not divide unresolved call sites by all call sites in the library sources",
            new StatisticsCallSites(dir, "mu").cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Unresolved Calls, %=25.0000")
        );
    }

    @Test
    void resolvesCallsThatPassTypesOfDependencies(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 30);
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/ab")).resolve("Ext.java"),
            String.format(
                "package ab;%nimport ext.Böx;%nfinal class Ext {%nstatic int take(Böx box) { return 0; }%nint run(Böx box) { return 0%s; } }%n",
                IntStream.range(0, total).mapToObj(i -> " + take(box)").collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not resolve the calls whose arguments have a type that a dependency declares",
            new StatisticsCallSites(
                dir,
                Collections.singletonList(
                    new CompiledJar(
                        Files.createDirectories(dir.resolve("jars")),
                        "ext/Böx",
                        "package ext; public class Böx { }"
                    ).path()
                ),
                "ab"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Static Methods=%d", total))
        );
    }

    @Test
    void countsCallsIntoDependenciesAsOutside(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 30);
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/ab")).resolve("Ext.java"),
            String.format(
                "package ab;%nimport far.Away;%nfinal class Ext {%nvoid run() {%n%s} }%n",
                IntStream.range(0, total).mapToObj(i -> "Away.go();\n").collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count the calls that reach a dependency as calls outside of the library",
            new StatisticsCallSites(
                dir,
                Collections.singletonList(
                    new CompiledJar(
                        Files.createDirectories(dir.resolve("jars")),
                        "far/Away",
                        "package far; public class Away { public static void go() { } }"
                    ).path()
                ),
                "ab"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Outside Calls=%d", total))
        );
    }

    @Test
    void countsCallsIntoDependencyThatSharesPackageOfLibraryAsOutside(@TempDir final Path dir) throws IOException {
        final int total = ThreadLocalRandom.current().nextInt(1, 30);
        Files.write(
            Files.createDirectories(dir.resolve("src/main/java/ab")).resolve("Ext.java"),
            String.format(
                "package ab;%nimport ab.far.Away;%nfinal class Ext {%nvoid run() {%nnew Away();%n%s} }%n",
                IntStream.range(0, total).mapToObj(i -> "Away.go();\n").collect(Collectors.joining())
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not count the calls into a dependency as outside when it shares a package with the library",
            new StatisticsCallSites(
                dir,
                Collections.singletonList(
                    new CompiledJar(
                        Files.createDirectories(dir.resolve("jars")),
                        "ab/far/Away",
                        "package ab.far; public class Away { public static void go() { } }"
                    ).path()
                ),
                "ab"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Outside Calls=%d", total + 1))
        );
    }
}
