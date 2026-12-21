package filter.statistics;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.apache.commons.csv.CSVRecord;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class DisposableSitesTest {

    @Test
    void labelsAllocationWhoseObjectServesOneCallAsDisposable(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ab.Use,run(Ljava/lang/Object;)Ljava/lang/String;,ab.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose object is only the receiver of one call as disposable",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "ab/Use", "package ab; final class Fmt { String show(Object v) { return String.valueOf(v); } } public final class Use { String run(Object v) { return new Fmt().show(v); } }").path()),
                Collections.emptyList(),
                "ab"
            ).sites().get("ab.Use,run(Ljava/lang/Object;)Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.DISPOSABLE))
        );
    }

    @Test
    void labelsAllocationWithArgumentsBetweenConstructorAndCallAsDisposable(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ac.Use,run(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;,ac.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation as disposable when the arguments of its one call are evaluated after its constructor",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "ac/Use", "package ac; final class Fmt { Fmt(int w) { } String show(String s, int n) { return s; } } final class Use { String run(String a, String b) { return new Fmt(a.length()).show(b.trim(), Math.max(a.length(), 2)); } }").path()),
                Collections.emptyList(),
                "ac"
            ).sites().get("ac.Use,run(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.DISPOSABLE))
        );
    }

    @Test
    void labelsAllocationWhoseObjectReceivesInterfaceCallAsDisposable(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ad.Use,run()I,ad.Impl,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose object receives one interface call as disposable",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "ad/Use", "package ad; interface Face { int call(); } final class Impl implements Face { public int call() { return 1; } } final class Use { int run() { return ((Face) new Impl()).call(); } }").path()),
                Collections.emptyList(),
                "ad"
            ).sites().get("ad.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.DISPOSABLE))
        );
    }

    @Test
    void labelsAllocationWhoseObjectReceivesPrivateCallThroughInvokespecialAsDisposable(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ae.Self,run()I,ae.Self,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose object receives one private call through invokespecial as disposable",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "ae/Self", "package ae; final class Self { private int hidden() { return 1; } int run() { return new Self().hidden(); } }", "--release", "8").path()),
                Collections.emptyList(),
                "ae"
            ).sites().get("ae.Self,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.DISPOSABLE))
        );
    }

    @Test
    void labelsAllocationWhoseOneCallReturnsItsOwnClassAsChained(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,af.Use,run()Ljava/lang/String;,af.Kit,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose one call returns the class of its object, as a fluent builder does, as chained",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "af/Use", "package af; final class Kit { Kit a() { return this; } String b() { return \"b\"; } } final class Use { String run() { return new Kit().a().b(); } }").path()),
                Collections.emptyList(),
                "af"
            ).sites().get("af.Use,run()Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.CHAINED))
        );
    }

    @Test
    void labelsStringConcatenationThroughBuilderAsChained(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ag.Glue,glue(Ljava/lang/String;I)Ljava/lang/String;,java.lang.StringBuilder,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label the string builder that the compiler allocates for a concatenation as chained",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "ag/Glue", "package ag; final class Glue { String glue(String a, int b) { return a + b; } }", "--release", "17", "-XDstringConcat=inline").path()),
                Collections.emptyList(),
                "ag"
            ).sites().get("ag.Glue,glue(Ljava/lang/String;I)Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.CHAINED))
        );
    }

    @Test
    void labelsAllocationPassedAsArgumentAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ah.Use,keep(Ljava/util/List;)V,ah.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose object is passed as an argument as kept",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "ah/Use", "package ah; final class Fmt { } final class Use { void keep(java.util.List<Object> list) { list.add(new Fmt()); } }").path()),
                Collections.emptyList(),
                "ah"
            ).sites().get("ah.Use,keep(Ljava/util/List;)V").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationStoredInLocalVariableAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ai.Use,run()I,ai.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose object is stored in a local variable as kept",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "ai/Use", "package ai; final class Fmt { int size() { return 1; } } final class Use { int run() { final Fmt fmt = new Fmt(); return fmt.size(); } }").path()),
                Collections.emptyList(),
                "ai"
            ).sites().get("ai.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationStoredInFieldAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,aj.Use,run()V,aj.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose object is stored in a field as kept",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "aj/Use", "package aj; final class Fmt { } final class Use { private Object fmt; void run() { this.fmt = new Fmt(); } }").path()),
                Collections.emptyList(),
                "aj"
            ).sites().get("aj.Use,run()V").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsReturnedAllocationAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ak.Use,run()Ljava/lang/Object;,ak.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose object is returned as kept",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "ak/Use", "package ak; final class Fmt { } final class Use { Object run() { return new Fmt(); } }").path()),
                Collections.emptyList(),
                "ak"
            ).sites().get("ak.Use,run()Ljava/lang/Object;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsThrownAllocationAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,al.Use,run()V,java.lang.IllegalStateException,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose object is thrown as kept",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "al/Use", "package al; final class Use { void run() { throw new IllegalStateException(\"no\"); } }").path()),
                Collections.emptyList(),
                "al"
            ).sites().get("al.Use,run()V").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsDroppedAllocationAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,am.Use,run()V,am.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose object is dropped without any call as kept",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "am/Use", "package am; final class Fmt { } final class Use { void run() { new Fmt(); } }").path()),
                Collections.emptyList(),
                "am"
            ).sites().get("am.Use,run()V").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhoseFieldIsReadAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,an.Use,run()I,an.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose field is read as kept",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "an/Use", "package an; final class Fmt { int size = 3; } final class Use { int run() { return new Fmt().size; } }").path()),
                Collections.emptyList(),
                "an"
            ).sites().get("an.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsBranchesOfConditionalReceiverAsDisposable(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ao.Use,run(Z)Ljava/lang/String;,ao.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label the allocations of a conditional whose result receives one call as disposable",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "ao/Use", "package ao; final class Fmt { Fmt(int w) { } String show() { return \"\"; } } final class Use { String run(boolean flag) { return (flag ? new Fmt(1) : new Fmt(2)).show(); } }").path()),
                Collections.emptyList(),
                "ao"
            ).sites().get("ao.Use,run(Z)Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.DISPOSABLE))
        );
    }

    @Test
    void labelsAllocationPassedToConstructorOfDisposableAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ap.Use,run()Ljava/lang/String;,ap.Pad,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose object is passed to the constructor of another as kept",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "ap/Use", "package ap; final class Pad { } final class Fmt { Fmt(Pad pad) { } String show() { return \"\"; } } final class Use { String run() { return new Fmt(new Pad()).show(); } }").path()),
                Collections.emptyList(),
                "ap"
            ).sites().get("ap.Use,run()Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationBoundToMethodReferenceAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,aq.Use,run()Ljava/util/function/Supplier;,aq.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation that a method reference binds as kept",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "aq/Use", "package aq; final class Fmt { String show() { return \"\"; } } final class Use { java.util.function.Supplier<String> run() { return new Fmt()::show; } }").path()),
                Collections.emptyList(),
                "aq"
            ).sites().get("aq.Use,run()Ljava/util/function/Supplier;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void findsMixedAllocationSiteThroughAnotherSiteOfItsBody(@TempDir final Path dir) throws IOException {
        final int site = ThreadLocalRandom.current().nextInt(1, 100_000);
        final List<CSVRecord> rows = new ProbedRows(
            String.format("%d,new,ar.Use,run()Ljava/lang/Object;,ar.Fmt,,,,,4", site + 3),
            String.format("%d,virtual,ar.Use,run()Ljava/lang/Object;,ar.Fmt,show,()Ljava/lang/String;,ar.Fmt,ar.Fmt,7", site + 2)
        ).all();
        MatcherAssert.assertThat(
            "does not find which of two allocation sites of one class ran through the number of another site of its method",
            new DisposableSites(
                Collections.singletonList(new CompiledJar(dir, "ar/Use", "package ar; final class Fmt { String show() { return \"\"; } } final class Use { Object run() { new Fmt().show(); return new Fmt(); } }").path()),
                Collections.emptyList(),
                "ar"
            ).sites().get("ar.Use,run()Ljava/lang/Object;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhoseOneCallReturnsSuperclassOfItsObjectAsChained(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,bz.Use,run()Ljava/lang/Object;,bz.Kid,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose one call returns a superclass of its object as chained",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "bz/Use",
                        "package bz; class Base { Base me() { return this; } } final class Kid extends Base { } final class Use { Object run() { return new Kid().me(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "bz"
            ).sites().get("bz.Use,run()Ljava/lang/Object;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.CHAINED))
        );
    }

    @Test
    void labelsAllocationWhoseOneCallReturnsInterfaceOfItsObjectAsChained(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,bb.Use,run()Lbb/Expr;,bb.Case,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose one call returns an interface of its object as chained",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "bb/Use",
                        "package bb; interface Expr { Expr opt(); } final class Case implements Expr { public Expr opt() { return this; } } final class Use { Expr run() { return new Case().opt(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "bb"
            ).sites().get("bb.Use,run()Lbb/Expr;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.CHAINED))
        );
    }

    @Test
    void labelsAllocationWhoseOneCallReturnsObjectAsChained(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,bc.Use,run()Ljava/lang/Object;,bc.Box,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose one call returns an object of any class as chained",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "bc/Use",
                        "package bc; final class Box { Object get() { return this; } } final class Use { Object run() { return new Box().get(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "bc"
            ).sites().get("bc.Use,run()Ljava/lang/Object;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.CHAINED))
        );
    }

    @Test
    void labelsAllocationWhoseOneCallReturnsInterfaceOfItsJdkAncestorAsChained(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,bd.Use,run()Ljava/lang/Object;,bd.Bag,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose one call returns an interface that a class of the JDK above its object implements as chained",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "bd/Use",
                        "package bd; final class Bag extends java.util.ArrayList<String> { java.util.Collection<String> self() { return this; } } final class Use { Object run() { return new Bag().self(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "bd"
            ).sites().get("bd.Use,run()Ljava/lang/Object;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.CHAINED))
        );
    }

    @Test
    void leavesOutClassesOutsideTheLibrary(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not leave out the allocations of a class outside the library",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "as/Use",
                        "package as; final class Fmt { String show() { return \"\"; } } final class Use { String run() { return new Fmt().show(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "as.Fmt"
            ).sites().keySet(),
            Matchers.empty()
        );
    }
}
