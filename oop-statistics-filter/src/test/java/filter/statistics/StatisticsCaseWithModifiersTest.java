package filter.statistics;

import filter.csv.Sheet;
import filter.tex.Floor;
import filter.tex.Libraries;
import filter.tex.Library;
import filter.tex.TexNumber;
import filter.tex.TexRows;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class StatisticsCaseWithModifiersTest {

    @Test
    void countsCallsOfStaticMethodByItsBytecode(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not count the calls of a generic static method that the JAR compiles",
            new StatisticsCaseWithModifiers(
                "Хвоя 1.0",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%nbz.Pine,first,(Ljava/util/List;)Ljava/lang/Object;,%d%n",
                        count
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "bz/Pine",
                        "package bz; final class Pine { static <T> T first(java.util.List<T> all) { return all.get(0); } }"
                    ).path()
                ),
                Collections.emptySet(),
                "bz"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Static Package-Private Methods=%d", count))
        );
    }

    @Test
    void countsCallsMissingFromBytecodeAsNotFound(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not count the calls of a method that no JAR compiles as not found",
            new StatisticsCaseWithModifiers(
                "Мох 2.1",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%ncy.Moss$$Proxy,grow,()V,%d%n",
                        count
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(dir, "cy/Moss", "package cy; class Moss { void grow() {} }").path()
                ),
                Collections.emptySet(),
                "cy"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Not Found Methods=%d", count))
        );
    }

    @Test
    void skipsCallsOfProxyInPackageOfLibrary(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "counts the calls of a proxy that the JDK put into a package of the library",
            new StatisticsCaseWithModifiers(
                "Вяз 0.8",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%nvz.Elm,grow,()V,%d%nvz.$Proxy%d,grow,()V,%d%n",
                        count,
                        ThreadLocalRandom.current().nextInt(0, 1000),
                        ThreadLocalRandom.current().nextInt(1, 100_000)
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(dir, "vz/Elm", "package vz; class Elm { void grow() {} }").path()
                ),
                Collections.emptySet(),
                "vz"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Total=%d", count))
        );
    }

    @Test
    void countsCallsOfClassThatDerbyCompilesAsNotFound(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not count the calls of a class that Derby compiled from an SQL statement as not found",
            new StatisticsCaseWithModifiers(
                "Вяз 0.9",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%norg.apache.derby.exe.ac3b9e0c1dx07f4x8a20x4d1ex0000a9c27e410,e0,()Ljava/lang/Object;,%d%n",
                        count
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(dir, "vz/Elm", "package vz; class Elm { void grow() {} }").path()
                ),
                Collections.emptySet(),
                "org.apache.derby"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Not Found Methods=%d", count))
        );
    }

    @Test
    void countsCallsOfUnexplainedClassAsStray(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not count the calls of a method that neither a JAR nor a generated class explains as stray",
            new StatisticsCaseWithModifiers(
                "Дуб 5.2",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%ndb.Oak,grow,()V,3%ndb.Acorn,fall,()V,%d%n",
                        count
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(dir, "db/Oak", "package db; class Oak { void grow() {} }").path()
                ),
                Collections.emptySet(),
                "db"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Stray Methods=%d", count))
        );
    }

    @Test
    void countsNoCallsOfGeneratedClassesAsStray(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "counts the calls of a compiled method or of a class that Derby compiled as stray",
            new StatisticsCaseWithModifiers(
                "Клён 1.4",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%nkl.Maple,grow,()V,%d%norg.apache.derby.exe.ac51c07e3bx02d9x7be4x1f60x00003c5a8e9%02x,e0,()V,%d%n",
                        ThreadLocalRandom.current().nextInt(1, 50_000),
                        ThreadLocalRandom.current().nextInt(0, 256),
                        ThreadLocalRandom.current().nextInt(1, 50_000)
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(dir, "kl/Maple", "package kl; class Maple { void grow() {} }").path()
                ),
                Collections.emptySet(),
                "kl",
                "org.apache.derby.exe"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Stray Methods=0")
        );
    }

    @Test
    void countsCallsOfBridgeAsSynthetic(@TempDir final Path dir) throws IOException {
        final int bridge = ThreadLocalRandom.current().nextInt(1, 50_000);
        MatcherAssert.assertThat(
            "does not count the calls of a bridge as synthetic",
            new StatisticsCaseWithModifiers(
                "Чаша 0.4",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%ntu.Cup,get,()Ljava/lang/Object;,%d%ntu.Cup,get,()Ljava/lang/String;,%d%n",
                        bridge,
                        bridge + ThreadLocalRandom.current().nextInt(1, 50_000)
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "tu/Cup",
                        "package tu; final class Cup implements java.util.function.Supplier<String> { public String get() { return \"\"; } }"
                    ).path()
                ),
                Collections.emptySet(),
                "tu"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Synthetic Methods=%d", bridge))
        );
    }

    @Test
    void skipsCallsOutsideItsPackages(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not skip the calls of a method outside the packages of the library",
            new StatisticsCaseWithModifiers(
                "Ель 3.3",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%nfr.Fir,grow,()V,7%nfx.Fox,run,()V,%d%n",
                        ThreadLocalRandom.current().nextInt(1, 50_000)
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(dir, "fr/Fir", "package fr; class Fir { void grow() {} }").path()
                ),
                Collections.emptySet(),
                "fr"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Total=7")
        );
    }

    @Test
    void skipsCallsOfClassThatOnlyStartsWithNameOfItsClass(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not skip the calls of a class whose name only starts with the name of a class of the library",
            new StatisticsCaseWithModifiers(
                "Ива 1.7",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%ngr.Fir,grow,()V,5%ngr.FirTree,run,()V,%d%n",
                        ThreadLocalRandom.current().nextInt(1, 50_000)
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(dir, "gr/Fir", "package gr; class Fir { void grow() {} }").path()
                ),
                Collections.emptySet(),
                "gr.Fir"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Total=5")
        );
    }

    @Test
    void countsEachMethodThatRunEnteredOnce(@TempDir final Path dir) throws IOException {
        final int calls = ThreadLocalRandom.current().nextInt(2, 100_000);
        MatcherAssert.assertThat(
            "does not count each method that a run entered once, whatever the number of its calls",
            new StatisticsCaseWithModifiers(
                "Ель 0.3",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%ndz.Fir,grow,()V,%d%ndz.Fir,grow,()V,7%ndz.Fir,fall,()V,%d%nez.Oak,fall,()V,3%n",
                        calls,
                        calls + 1
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "dz/Fir",
                        "package dz; final class Fir { void grow() { } void fall() { } }"
                    ).path()
                ),
                Collections.emptySet(),
                "dz"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Distinct Methods=2")
        );
    }

    @Test
    void namesSharesThatTableOfLibrariesFinds(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not name its shares as the table of libraries asks for them",
            new TexRows(
                new Libraries(
                    new Sheet(
                        new StatisticsCaseWithModifiers(
                            "Ольха 2.6",
                            () -> new StringReader(
                                "class,method,descriptor,calls\nnk.Cup,size,()I,37\nnk.Cup,get,()Ljava/lang/String;,81\nnk.Cup,<init>,()V,22\nnk.Cup,get,()Ljava/lang/Object;,13\norg.apache.derby.exe.ac6f02b7d4x0e15x93a8x2c7bx00005d1f04a26,get,()V,7\n"
                            ),
                            Collections.singletonList(
                                new CompiledJar(
                                    dir,
                                    "nk/Cup",
                                    "package nk; final class Cup implements java.util.function.Supplier<String> { Cup() { } static int size() { return 1; } public String get() { return \"\"; } }"
                                ).path()
                            ),
                            Collections.emptySet(),
                            "nk",
                            "org.apache.derby.exe"
                        )
                    )
                )
            ).text(),
            Matchers.containsString("Ольха 2.6 & 23.13 & 50.63 & 13.75 & 8.13 \\\\")
        );
    }

    @Test
    void namesColumnsThatNumbersOfPaperFind(@TempDir final Path dir) throws IOException {
        final List<Library> kept = new Floor(
            new Libraries(
                new Sheet(
                    new StatisticsCaseWithModifiers(
                        "Ольха 2.6",
                        () -> new StringReader(
                            "class,method,descriptor,calls\nnk.Cup,size,()I,37\nnk.Cup,get,()Ljava/lang/String;,81\nnk.Cup,<init>,()V,22\nnk.Cup,get,()Ljava/lang/Object;,13\norg.apache.derby.exe.ac6f02b7d4x0e15x93a8x2c7bx00005d1f04a26,get,()V,4\nnk.Mug,fill,()V,3\n"
                        ),
                        Collections.singletonList(
                            new CompiledJar(
                                dir,
                                "nk/Cup",
                                "package nk; final class Cup implements java.util.function.Supplier<String> { Cup() { } static int size() { return 1; } public String get() { return \"\"; } }"
                            ).path()
                        ),
                        Collections.emptySet(),
                        "nk",
                        "org.apache.derby.exe"
                    )
                )
            ),
            6L
        ).kept();
        MatcherAssert.assertThat(
            "does not name its columns as the numbers of the paper ask for them",
            Stream.of(
                "count-static", "count-instance", "count-constructors", "count-synthetic", "count-unmatched",
                "mean-static", "mean-instance", "mean-constructors", "mean-synthetic", "mean-unmatched",
                "pooled-static", "peak-stray"
            ).map(name -> new TexNumber(kept, name).text()).collect(Collectors.toList()),
            Matchers.contains(
                "37%\n", "81%\n", "22%\n", "13%\n", "7%\n",
                "23.1%\n", "50.6%\n", "13.8%\n", "8.1%\n", "4.4%\n",
                "23.1%\n", "3%\n"
            )
        );
    }

    @Test
    void countsCallsOfStaticMethodsOfEveryAccessForPaper(@TempDir final Path dir) throws IOException {
        final long unit = ThreadLocalRandom.current().nextLong(1, 1_000_000L);
        MatcherAssert.assertThat(
            "does not count the calls of static methods of every access as the paper asks for them",
            new TexNumber(
                new Libraries(
                    new Sheet(
                        new StatisticsCaseWithModifiers(
                            "Кувшин 1.4",
                            () -> new StringReader(
                                String.format(
                                    Locale.ROOT,
                                    "class,method,descriptor,calls%njg.Jug,a,()V,%d%njg.Jug,b,()V,%d%njg.Jug,c,()V,%d%njg.Jug,d,()V,%d%njg.Jug,e,()V,%d%njg.Jug,f,()V,%d%njg.Jug,g,()V,%d%njg.Jug,h,()V,%d%n",
                                    unit, 2 * unit, 4 * unit, 8 * unit, 16 * unit, 32 * unit, 64 * unit, 128 * unit
                                )
                            ),
                            Collections.singletonList(new CompiledJar(dir, "jg/Jug", "package jg; class Jug { private void a() { } void b() { } protected void c() { } public void d() { } private static void e() { } static void f() { } protected static void g() { } public static void h() { } }").path()),
                            Collections.emptySet(),
                            "jg"
                        )
                    )
                ),
                "count-static"
            ).text(),
            Matchers.equalTo(String.format(Locale.ROOT, "%,d%%%n", 240 * unit))
        );
    }

    @Test
    void countsCallsOfInstanceMethodsOfEveryAccessForPaper(@TempDir final Path dir) throws IOException {
        final long unit = ThreadLocalRandom.current().nextLong(1, 1_000_000L);
        MatcherAssert.assertThat(
            "does not count the calls of instance methods of every access as the paper asks for them",
            new TexNumber(
                new Libraries(
                    new Sheet(
                        new StatisticsCaseWithModifiers(
                            "Кувшин 1.4",
                            () -> new StringReader(
                                String.format(
                                    Locale.ROOT,
                                    "class,method,descriptor,calls%njg.Jug,a,()V,%d%njg.Jug,b,()V,%d%njg.Jug,c,()V,%d%njg.Jug,d,()V,%d%njg.Jug,e,()V,%d%njg.Jug,f,()V,%d%njg.Jug,g,()V,%d%njg.Jug,h,()V,%d%n",
                                    unit, 2 * unit, 4 * unit, 8 * unit, 16 * unit, 32 * unit, 64 * unit, 128 * unit
                                )
                            ),
                            Collections.singletonList(new CompiledJar(dir, "jg/Jug", "package jg; class Jug { private void a() { } void b() { } protected void c() { } public void d() { } private static void e() { } static void f() { } protected static void g() { } public static void h() { } }").path()),
                            Collections.emptySet(),
                            "jg"
                        )
                    )
                ),
                "count-instance"
            ).text(),
            Matchers.equalTo(String.format(Locale.ROOT, "%,d%%%n", 15 * unit))
        );
    }

    @Test
    void sharesCallsOfMethodsOfEveryAccessInTableOfLibraries(@TempDir final Path dir) throws IOException {
        final long unit = ThreadLocalRandom.current().nextLong(1, 1_000_000L);
        MatcherAssert.assertThat(
            "does not share the calls of methods of every access as the table of libraries asks for them",
            new TexRows(
                new Libraries(
                    new Sheet(
                        new StatisticsCaseWithModifiers(
                            "Кувшин 1.4",
                            () -> new StringReader(
                                String.format(
                                    Locale.ROOT,
                                    "class,method,descriptor,calls%njg.Jug,a,()V,%d%njg.Jug,b,()V,%d%njg.Jug,c,()V,%d%njg.Jug,d,()V,%d%njg.Jug,e,()V,%d%njg.Jug,f,()V,%d%njg.Jug,g,()V,%d%njg.Jug,h,()V,%d%n",
                                    unit, 2 * unit, 4 * unit, 8 * unit, 16 * unit, 32 * unit, 64 * unit, 128 * unit
                                )
                            ),
                            Collections.singletonList(new CompiledJar(dir, "jg/Jug", "package jg; class Jug { private void a() { } void b() { } protected void c() { } public void d() { } private static void e() { } static void f() { } protected static void g() { } public static void h() { } }").path()),
                            Collections.emptySet(),
                            "jg"
                        )
                    )
                )
            ).text(),
            Matchers.containsString("Кувшин 1.4 & 94.12 & 5.88 & 0.00 & 0.00 \\\\")
        );
    }

    @Test
    void countsCallsOfUnsourcedClassApart(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not count the calls of a class that no production source declares apart",
            new StatisticsCaseWithModifiers(
                "Пул 5.0",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%npe.HikariProxyСвязь,close,()V,%d%npe.Пул,take,()V,17%n",
                        count
                    )
                ),
                Arrays.asList(
                    new CompiledJar(dir, "pe/HikariProxyСвязь", "package pe; class HikariProxyСвязь { void close() {} }").path(),
                    new CompiledJar(dir, "pe/Пул", "package pe; class Пул { void take() {} }").path()
                ),
                Collections.singleton("pe.HikariProxyСвязь"),
                "pe"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Unsourced Methods=%d", count))
        );
    }

    @Test
    void keepsKindOfCallsOfUnsourcedClass(@TempDir final Path dir) throws IOException {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        MatcherAssert.assertThat(
            "does not keep the kind of the calls of a class that no production source declares",
            new StatisticsCaseWithModifiers(
                "Кафка 3.4",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT, "class,method,descriptor,calls%npf.ЗапросData,read,()V,%d%n", count
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(dir, "pf/ЗапросData", "package pf; class ЗапросData { static void read() {} }").path()
                ),
                Collections.singleton("pf.ЗапросData"),
                "pf"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Static Package-Private Methods=%d", count))
        );
    }

    @Test
    void countsNoUnmatchedCallsAsUnsourced(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "counts the calls that match no compiled method as unsourced",
            new StatisticsCaseWithModifiers(
                "Шаблон 4.1",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%npg.IntObjectHashMap,grow,(I)V,%d%n",
                        ThreadLocalRandom.current().nextInt(1, 100_000)
                    )
                ),
                Collections.singletonList(
                    new CompiledJar(dir, "pg/IntObjectHashMap", "package pg; class IntObjectHashMap { void put() {} }").path()
                ),
                Collections.singleton("pg.IntObjectHashMap"),
                "pg"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Unsourced Methods=0")
        );
    }

    @Test
    void writesShareWithPointUnderCommaDecimalLocale(@TempDir final Path dir) throws IOException {
        final Path jar = new CompiledJar(dir, "pk/Ель", "package pk; class Ель { void grow() {} }").path();
        final Locale origin = Locale.getDefault();
        final List<String> cells;
        try {
            Locale.setDefault(Locale.GERMANY);
            cells = new StatisticsCaseWithModifiers(
                "Ель 3.7",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%npk.Ель$$Proxy,grow,()V,%d%n",
                        ThreadLocalRandom.current().nextInt(1, 100_000)
                    )
                ),
                Collections.singletonList(jar),
                Collections.emptySet(),
                "pk"
            ).cells().stream()
                .map(cell -> String.format(Locale.ROOT, "%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList());
        } finally {
            Locale.setDefault(origin);
        }
        MatcherAssert.assertThat(
            "does not write a share with a decimal point under a default locale with a decimal comma",
            cells,
            Matchers.hasItem("Not Found Methods, %=100.0000")
        );
    }
}
