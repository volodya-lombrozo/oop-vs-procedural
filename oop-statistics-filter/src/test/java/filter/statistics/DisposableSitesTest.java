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

    @Test
    void labelsAllocationWhoseConstructorStoresItInStaticFieldAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ca.Use,run()Ljava/lang/String;,ca.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose constructor stores the new object in a static field as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "ca/Use",
                        "package ca; final class Fmt { static Object last; Fmt() { last = this; } String show() { return \"\"; } } final class Use { String run() { return new Fmt().show(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "ca"
            ).sites().get("ca.Use,run()Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhoseConstructorPassesItToAnotherObjectAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,cb.Use,run()I,cb.Ctx,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose constructor passes the new object to another object that keeps it as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "cb/Use",
                        "package cb; final class Body { private final Object owner; Body(Object owner) { this.owner = owner; } } final class Ctx { private final Body body; Ctx() { this.body = new Body(this); } int size() { return 1; } } final class Use { int run() { return new Ctx().size(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "cb"
            ).sites().get("cb.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhoseCalledMethodStoresItAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,cc.Use,run()Ljava/lang/String;,cc.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose one call stores the object in a static field as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "cc/Use",
                        "package cc; final class Fmt { static Object last; String show() { last = this; return \"\"; } } final class Use { String run() { return new Fmt().show(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "cc"
            ).sites().get("cc.Use,run()Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhoseCalledMethodReturnsItFromHelperAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,cd.Use,run()Ljava/lang/String;,cd.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose one call hands the object to a method that returns it as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "cd/Use",
                        "package cd; final class Fmt { String show() { return String.valueOf(Fmt.echo(this) != null); } private static Object echo(Object o) { return o; } } final class Use { String run() { return new Fmt().show(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "cd"
            ).sites().get("cd.Use,run()Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhoseSuperclassConstructorLeaksItAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ce.Use,run()Ljava/lang/String;,ce.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose superclass constructor stores the new object in a static field as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "ce/Use",
                        "package ce; class Base { static Object last; Base() { last = this; } } final class Fmt extends Base { String show() { return \"\"; } } final class Use { String run() { return new Fmt().show(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "ce"
            ).sites().get("ce.Use,run()Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhosePrivateCalleeLeaksItDeepAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,cf.Use,run()I,cf.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose constructor leaks the object three private calls deep as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "cf/Use",
                        "package cf; final class Fmt { static Object[] all = new Object[1]; Fmt() { this.a(); } private void a() { this.b(); } private void b() { this.c(); } private void c() { all[0] = this; } int size() { return 2; } } final class Use { int run() { return new Fmt().size(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "cf"
            ).sites().get("cf.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhoseOverriddenHookLeaksItAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,cg.Use,run()Ljava/lang/String;,cg.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose superclass constructor calls a hook that the class of the object overrides to leak it as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "cg/Use",
                        "package cg; abstract class Base { Base() { this.hook(); } void hook() { } } final class Fmt extends Base { static Object last; @Override void hook() { last = this; } String show() { return \"\"; } } final class Use { String run() { return new Fmt().show(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "cg"
            ).sites().get("cg.Use,run()Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhoseConstructorCapturesItInLambdaAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ch.Use,run()Ljava/lang/String;,ch.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose constructor captures the new object in a method reference as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "ch/Use",
                        "package ch; final class Fmt { static Runnable last; Fmt() { last = this::toString; } String show() { return \"\"; } } final class Use { String run() { return new Fmt().show(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "ch"
            ).sites().get("ch.Use,run()Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationPassedToStaticReaderAsDisposable(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ci.Use,run()I,ci.Req,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose one call passes the object to a static method that only reads it as disposable",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "ci/Use",
                        "package ci; final class Req { int code() { return Conv.read(this); } int size() { return 3; } } final class Conv { static int read(Req req) { return req.size() > 0 ? 1 : 2; } } final class Use { int run() { return new Req().code(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "ci"
            ).sites().get("ci.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.DISPOSABLE))
        );
    }

    @Test
    void labelsAllocationPassedToInterfaceCallOfAnotherObjectAsUnresolved(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,cj.Use,run(Lcj/Sink;)V,cj.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose one call passes the object to an interface call of another object as unresolved",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "cj/Use",
                        "package cj; interface Sink { void take(Object o); } final class Fmt { private final Sink sink; Fmt(Sink sink) { this.sink = sink; } void go() { this.sink.take(this); } } final class Use { void run(Sink s) { new Fmt(s).go(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "cj"
            ).sites().get("cj.Use,run(Lcj/Sink;)V").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.UNRESOLVED))
        );
    }

    @Test
    void labelsAllocationWhoseCalleeIsNativeAsUnresolved(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ck.Use,run()I,ck.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose one call is a native method as unresolved",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "ck/Use",
                        "package ck; final class Fmt { native int go(); } final class Use { int run() { return new Fmt().go(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "ck"
            ).sites().get("ck.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.UNRESOLVED))
        );
    }

    @Test
    void labelsThreadStartedOnceAsNotDisposable(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,cm.Use,run(Ljava/lang/Runnable;)V,java.lang.Thread,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not keep a thread that is created only to be started out of the disposable sites",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "cm/Use",
                        "package cm; final class Use { void run(Runnable r) { new Thread(r).start(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "cm"
            ).sites().get("cm.Use,run(Ljava/lang/Runnable;)V").label(rows.get(0), rows),
            Matchers.not(Matchers.is(Optional.of(Disposal.DISPOSABLE)))
        );
    }

    @Test
    void labelsListCopyIteratedOnceAsNotDisposable(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,cn.Use,run(Ljava/util/List;)Ljava/lang/Object;,java.util.ArrayList,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not keep a copy of a list whose iterator outlives the call out of the disposable sites",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "cn/Use",
                        "package cn; final class Use { Object run(java.util.List<String> l) { return new java.util.ArrayList<>(l).iterator(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "cn"
            ).sites().get("cn.Use,run(Ljava/util/List;)Ljava/lang/Object;").label(rows.get(0), rows),
            Matchers.not(Matchers.is(Optional.of(Disposal.DISPOSABLE)))
        );
    }

    @Test
    void labelsBothSitesOfRecursiveLeakAsKept(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label both sites whose calls recurse into each other before one of them leaks the object as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "co/Use",
                        "package co; final class Fmt { static Object last; int a(int k) { return k > 0 ? this.b(k - 1) : 0; } int b(int k) { final int r = this.a(k); last = this; return r; } } final class Use { int run() { return new Fmt().a(3) + new Fmt().b(3); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "co"
            ).sites().get("co.Use,run()I").count(Disposal.KEPT),
            Matchers.is(2L)
        );
    }

    @Test
    void labelsAllocationWhoseSuperclassIsMissingAsUnresolved(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,cl.Use,run()Ljava/lang/String;,cl.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose superclass constructor no JAR holds as unresolved",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "cl/Use",
                        "package cl; final class Fmt extends Base { String show() { return \"\"; } } final class Use { String run() { return new Fmt().show(); } }",
                        Collections.singletonList(new CompiledJar(dir, "cl/Base", "package cl; public class Base { }").path())
                    ).path()
                ),
                Collections.emptyList(),
                "cl"
            ).sites().get("cl.Use,run()Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.UNRESOLVED))
        );
    }

    @Test
    void labelsAllocationBeyondTheBoundAsUnresolved(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,cp.Use,run()I,cp.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose callees run past the bound of the analysis as unresolved",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "cp/Use",
                        "package cp; final class Fmt { int a() { return this.b() + 1; } private int b() { return this.c() + 1; } private int c() { return this.d() + 1; } private int d() { return 1; } } final class Use { int run() { return new Fmt().a(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                3,
                "cp"
            ).sites().get("cp.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.UNRESOLVED))
        );
    }

    @Test
    void labelsSetCopyAskedForItsSizeAsDisposable(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,cq.Use,run(Ljava/util/List;)I,java.util.HashSet,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label a copy of a list into a set of the JDK that serves one call as disposable",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "cq/Use",
                        "package cq; final class Use { int run(java.util.List<String> l) { return new java.util.HashSet<>(l).size(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "cq"
            ).sites().get("cq.Use,run(Ljava/util/List;)I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.DISPOSABLE))
        );
    }

    @Test
    void labelsAllocationWhosePrivateSuperclassMethodLeaksItDespiteSubclassNamesakeAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,cr.Use,run()Ljava/lang/String;,cr.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose superclass constructor leaks it in a private method that a subclass method of the same name does not override as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "cr/Use",
                        "package cr; class Base { static Object last; Base() { this.init(); } private void init() { last = this; } } final class Fmt extends Base { public void init() { } String show() { return \"\"; } } final class Use { String run() { return new Fmt().show(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "cr"
            ).sites().get("cr.Use,run()Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhosePackagePrivateSuperclassMethodLeaksItDespiteNamesakeInAnotherPackageAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,eb.Use,run()I,eb.C,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose superclass leaks it in a package-private method that a namesake in another package does not override as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "eb/C",
                        "package eb; public class C extends ea.A { public void m() { } } final class Use { int run() { return new C().go(); } }",
                        Collections.singletonList(new CompiledJar(dir, "ea/A", "package ea; public class A { static Object last; void m() { last = this; } public int go() { this.m(); return 1; } }").path())
                    ).path()
                ),
                Collections.singletonList(new CompiledJar(dir, "ea/A", "package ea; public class A { static Object last; void m() { last = this; } public int go() { this.m(); return 1; } }").path()),
                "eb"
            ).sites().get("eb.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhoseMethodOverridesPackagePrivateMethodThroughIntermediateClassAndLeaksItAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ed.Use,run()I,ed.C,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose class leaks it in a method that overrides a package-private method of another package through a public method of an intermediate class as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "ed/C",
                        "package ed; public class C extends ec.A.B { static Object last; public void m() { last = this; } } final class Use { int run() { return new C().go(); } }",
                        Collections.singletonList(new CompiledJar(dir, "ec/A", "package ec; public class A { void m() { } public int go() { this.m(); return 1; } public static class B extends A { public void m() { } } }").path())
                    ).path()
                ),
                Collections.singletonList(new CompiledJar(dir, "ec/A", "package ec; public class A { void m() { } public int go() { this.m(); return 1; } public static class B extends A { public void m() { } } }").path()),
                "ed"
            ).sites().get("ed.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhosePackagePrivateLeakIsOverriddenInItsOwnPackageAsDisposable(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ef.Use,run()I,ef.C,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose superclass leaks it in a package-private method that an intermediate class of the same package overrides with a method that keeps it as disposable",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "ef/C",
                        "package ef; public class C extends ee.A.B { } final class Use { int run() { return new C().go(); } }",
                        Collections.singletonList(new CompiledJar(dir, "ee/A", "package ee; public class A { static Object last; void m() { last = this; } public int go() { this.m(); return 1; } public static class B extends A { public void m() { } } }").path())
                    ).path()
                ),
                Collections.singletonList(new CompiledJar(dir, "ee/A", "package ee; public class A { static Object last; void m() { last = this; } public int go() { this.m(); return 1; } public static class B extends A { public void m() { } } }").path()),
                "ef"
            ).sites().get("ef.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.DISPOSABLE))
        );
    }

    @Test
    void labelsAllocationWhoseConcatenationReachesLeakyToStringAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,eg.Use,run()Ljava/lang/String;,eg.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose call concatenates it into a string through a toString that leaks it as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "eg/Use",
                        "package eg; final class Fmt { static Object last; @Override public String toString() { last = this; return \"\"; } String show(String p) { return p + this; } } final class Use { String run() { return new Fmt().show(\"a\"); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "eg"
            ).sites().get("eg.Use,run()Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhoseDefaultMethodLeaksItAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,eh.Use,run()I,eh.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose one call is a default method of its interface that leaks it as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "eh/Use",
                        "package eh; interface Face { Object[] ALL = new Object[1]; default int go() { ALL[0] = this; return 1; } } final class Fmt implements Face { } final class Use { int run() { return new Fmt().go(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "eh"
            ).sites().get("eh.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationPassedToFinalMethodOfAnotherObjectThatLeaksItAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ei.Use,run()V,ei.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose call passes it to a final method of another object of a non-final class that leaks it as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "ei/Use",
                        "package ei; class Sink { static Object last; final void take(Object o) { last = o; } } final class Fmt { private final Sink sink = new Sink(); void go() { this.sink.take(this); } } final class Use { void run() { new Fmt().go(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "ei"
            ).sites().get("ei.Use,run()V").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhoseInheritedFinalizerLeaksItAsKept(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ej.Use,run()Ljava/lang/String;,ej.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose superclass has a finalizer that leaks it as kept",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "ej/Use",
                        "package ej; class Base { static Object last; @Override protected void finalize() { last = this; } } final class Fmt extends Base { String show() { return \"\"; } } final class Use { String run() { return new Fmt().show(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "ej"
            ).sites().get("ej.Use,run()Ljava/lang/String;").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.KEPT))
        );
    }

    @Test
    void labelsAllocationWhoseCalleeCannotBeAnalysedAsUnresolved(@TempDir final Path dir) throws IOException {
        final List<CSVRecord> rows = new ProbedRows(
            String.format(
                "%d,new,ek.Use,run()I,ek.Fmt,,,,,%d",
                ThreadLocalRandom.current().nextInt(1, 100_000), ThreadLocalRandom.current().nextInt(1, 100_000)
            )
        ).all();
        MatcherAssert.assertThat(
            "does not label an allocation whose one call has a body that the data flow analysis cannot follow as unresolved",
            new DisposableSites(
                Collections.singletonList(
                    new CompiledJar(
                        dir, "ek/Use",
                        "package ek; final class Use { int run() { return new Fmt().go(); } }",
                        Collections.singletonList(new CompiledJar(dir, "ek/Fmt", "package ek; public final class Fmt { public int go() { return 1; } }").path())
                    ).path()
                ),
                Collections.singletonList(new MalformedJar(dir, "ek/Fmt", "go").path()),
                "ek"
            ).sites().get("ek.Use,run()I").label(rows.get(0), rows),
            Matchers.is(Optional.of(Disposal.UNRESOLVED))
        );
    }
}
