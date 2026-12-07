package filter.statistics;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class CompiledMethodsTest {

    @Test
    void labelsStaticMethodByItsFlags(@TempDir final Path dir) throws IOException {
        final String name = String.format("twice%d", ThreadLocalRandom.current().nextInt(1, 1000));
        MatcherAssert.assertThat(
            "does not label a public static method as static and public",
            new CompiledMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "ёж/Колючка",
                        String.format(
                            "package ёж; public final class Колючка { public static int %s(int x) { return x * 2; } }",
                            name
                        )
                    ).path()
                )
            ).methods().get(String.format("ёж.Колючка.%s(int)", name)).get(0).isStaticPublic(),
            Matchers.is(true)
        );
    }

    @Test
    void namesGenericParametersByTheirErasure(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not name generic parameters by their erasure, as YourKit does",
            new CompiledMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qz/Box",
                        "package qz; class Box<T extends Number> { <K> void put(K key, T value, java.util.List<String> all) {} }"
                    ).path()
                )
            ).methods(),
            Matchers.hasKey("qz.Box.put(Object, Number, List)")
        );
    }

    @Test
    void namesNestedClassesWithTheirOuterClass(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not name nested classes and arrays as YourKit does",
            new CompiledMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "lv/Ring",
                        "package lv; class Ring { static final class Gem { void set(Ring.Gem other, long[][] grid, String... tags) {} } }"
                    ).path()
                )
            ).methods(),
            Matchers.hasKey("lv.Ring$Gem.set(Ring$Gem, long[][], String[])")
        );
    }

    @Test
    void labelsLambdaBodiesAsSynthetic(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label lambda bodies as synthetic",
            new CompiledMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "wx/Lamp",
                        "package wx; class Lamp { Runnable on(int v) { return () -> System.out.println(v); } }"
                    ).path()
                )
            ).methods().entrySet().stream()
                .filter(entry -> entry.getKey().contains("lambda$"))
                .map(entry -> entry.getValue().get(0).isSynthetic())
                .collect(Collectors.toList()),
            Matchers.contains(true)
        );
    }

    @Test
    void labelsBridgeMethodsAsSynthetic(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a bridge method as synthetic",
            new CompiledMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "mn/Pear",
                        "package mn; final class Pear implements Comparable<Pear> { public int compareTo(Pear p) { return 0; } }"
                    ).path()
                )
            ).methods().get("mn.Pear.compareTo(Object)").get(0).isSynthetic(),
            Matchers.is(true)
        );
    }

    @Test
    void labelsInterfaceMethodsAsPublic(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a default method of an interface as public, although it has no word public",
            new CompiledMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "op/Gate",
                        "package op; interface Gate { default int size() { return 1; } }"
                    ).path()
                )
            ).methods().get("op.Gate.size()").get(0).isInstancePublic(),
            Matchers.is(true)
        );
    }

    @Test
    void readsMethodsOfEveryJar(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not read the methods of the second JAR",
            new CompiledMethods(
                Arrays.asList(
                    new CompiledJar(dir, "rs/One", "package rs; class One { void a() {} }").path(),
                    new CompiledJar(dir, "rs/Two", "package rs; class Two { private void b() {} }").path()
                )
            ).methods().get("rs.Two.b()").get(0).isInstancePrivate(),
            Matchers.is(true)
        );
    }

    @Test
    void ranksMethodBeforeItsBridge(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not rank the method before the bridge that has the same text",
            new CompiledMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "tu/Cup",
                        "package tu; final class Cup implements java.util.function.Supplier<String> { public String get() { return \"\"; } }"
                    ).path()
                )
            ).methods().get("tu.Cup.get()").stream()
                .map(kind -> kind.isSynthetic())
                .collect(Collectors.toList()),
            Matchers.contains(false, true)
        );
    }

    @Test
    void labelsDifferentMethodsWithSameTextAsAmbiguous(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label two different methods that YourKit names alike as ambiguous",
            new CompiledMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "gh/Day",
                        "package gh; class Day { void at(java.util.Date d) {} static void at(java.sql.Date d) {} }"
                    ).path()
                )
            ).methods().get("gh.Day.at(Date)").stream()
                .map(kind -> kind.isAmbiguous())
                .collect(Collectors.toList()),
            Matchers.contains(true)
        );
    }

    @Test
    void readsClassesThatMultiReleaseJarGivesToTheRelease(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not read the class that a multi-release JAR gives to the release that ran",
            new CompiledMethods(
                Collections.singletonList(
                    new MultiReleaseJar(
                        dir,
                        new CompiledJar(dir, "kl/Walk", "package kl; class Walk { void old() {} }").path(),
                        new CompiledJar(dir, "kl/Walk", "package kl; class Walk { void fresh() {} }").path(),
                        11
                    ).path()
                ),
                17
            ).methods(),
            Matchers.allOf(Matchers.hasKey("kl.Walk.fresh()"), Matchers.not(Matchers.hasKey("kl.Walk.old()")))
        );
    }

    @Test
    void ignoresClassesForNewerRelease(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "reads a class that a multi-release JAR keeps for a release newer than the one that ran",
            new CompiledMethods(
                Collections.singletonList(
                    new MultiReleaseJar(
                        dir,
                        new CompiledJar(dir, "yz/Step", "package yz; class Step { void base() {} }").path(),
                        new CompiledJar(dir, "yz/Step", "package yz; class Step { void later() {} }").path(),
                        21
                    ).path()
                ),
                17
            ).methods(),
            Matchers.not(Matchers.hasKey("yz.Step.later()"))
        );
    }
}
