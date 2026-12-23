package filter.statistics;

import filter.app.FakeApp;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class SourcedMethodsTest {

    @Test
    void labelsSelflessMethodOfClassWithoutSourceAsUnsourced(@TempDir final Path dir) throws IOException {
        final String name = String.format("msg%d$str", ThreadLocalRandom.current().nextInt(1, 100_000));
        final List<Path> jars = Arrays.asList(
            new CompiledJar(dir, "ua/Лог", "package ua; public interface Лог { String warn(); }").path(),
            new CompiledJar(
                dir,
                "ua/Лог_$logger",
                String.format(
                    "package ua; public final class Лог_$logger { protected String %s() { return \"warn\"; } }",
                    name
                )
            ).path()
        );
        MatcherAssert.assertThat(
            "does not label a selfless method of a class that no production source declares as unsourced",
            new SourcedMethods(
                new SelflessMethods(jars, Collections.emptyList(), "ua"),
                jars,
                new FakeApp(new SourceTree(dir, "ua/Лог.java", "package ua; public interface Лог { String warn(); }").path())
            ).methods().get(String.format("ua.Лог_$logger.%s()Ljava/lang/String;", name)),
            Matchers.is(Selflessness.UNSOURCED)
        );
    }

    @Test
    void labelsBoundMethodOfClassWithoutSourceAsUnsourced(@TempDir final Path dir) throws IOException {
        final List<Path> jars = Arrays.asList(
            new CompiledJar(dir, "ub/Hand", "package ub; final class Hand { int cut(int x) { return x; } }").path(),
            new CompiledJar(dir, "ub/Proxy", "package ub; final class Proxy { private int n; int get() { return this.n; } }").path()
        );
        MatcherAssert.assertThat(
            "does not label a bound method of a class that no production source declares as unsourced",
            new SourcedMethods(
                new SelflessMethods(jars, Collections.emptyList(), "ub"),
                jars,
                new FakeApp(new SourceTree(dir, "ub/Hand.java", "package ub; final class Hand { }").path())
            ).methods().get("ub.Proxy.get()I"),
            Matchers.is(Selflessness.UNSOURCED)
        );
    }

    @Test
    void keepsLabelOfMethodWhoseClassHasSource(@TempDir final Path dir) throws IOException {
        final String name = String.format("trim%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = String.format(
            "package uc; public final class Шнур { public String %s(String s) { return s.trim(); } }", name
        );
        final List<Path> jars = Collections.singletonList(new CompiledJar(dir, "uc/Шнур", source).path());
        MatcherAssert.assertThat(
            "does not keep the label of a method whose class has a production source",
            new SourcedMethods(
                new SelflessMethods(jars, Collections.emptyList(), "uc"),
                jars,
                new FakeApp(new SourceTree(dir, "uc/Шнур.java", source).path())
            ).methods().get(String.format("uc.Шнур.%s(Ljava/lang/String;)Ljava/lang/String;", name)),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void keepsLabelOfNestedClassWhoseFileHasSource(@TempDir final Path dir) throws IOException {
        final String source = "package ud; final class Box { static final class Lid { int open(int x) { return x + 1; } } }";
        final List<Path> jars = Collections.singletonList(new CompiledJar(dir, "ud/Box", source).path());
        MatcherAssert.assertThat(
            "does not keep the label of a method of a nested class whose file has a production source",
            new SourcedMethods(
                new SelflessMethods(jars, Collections.emptyList(), "ud"),
                jars,
                new FakeApp(new SourceTree(dir, "ud/Box.java", source).path())
            ).methods().get("ud.Box$Lid.open(I)I"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void keepsLabelOfNestedClassCompiledWithoutSourceFileName(@TempDir final Path dir) throws IOException {
        final String name = String.format("twist%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = String.format(
            "package uh; final class Гайка { static final class Болт { int %s(int x) { return x - 3; } } }", name
        );
        final List<Path> jars = Collections.singletonList(
            new CompiledJar(dir, "uh/Гайка", source, "--release", "17", "-g:none").path()
        );
        MatcherAssert.assertThat(
            "does not keep the label of a nested class whose class file names no source file but whose outer class has a production source",
            new SourcedMethods(
                new SelflessMethods(jars, Collections.emptyList(), "uh"),
                jars,
                new FakeApp(new SourceTree(dir, "uh/Гайка.java", source).path())
            ).methods().get(String.format("uh.Гайка$Болт.%s(I)I", name)),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsClassCompiledWithoutSourceFileNameAndWithoutFileAsUnsourced(@TempDir final Path dir) throws IOException {
        final String source = "package ui; final class Cog { int mesh(int x) { return x; } }";
        final List<Path> jars = Arrays.asList(
            new CompiledJar(dir, "ui/Cog", source).path(),
            new CompiledJar(
                dir,
                "ui/$Cog$Definition",
                "package ui; final class $Cog$Definition { int build(int x) { return x * 7; } }",
                "--release", "17", "-g:none"
            ).path()
        );
        MatcherAssert.assertThat(
            "does not label a class whose class file names no source file and whose top-level name has no production source as unsourced",
            new SourcedMethods(
                new SelflessMethods(jars, Collections.emptyList(), "ui"),
                jars,
                new FakeApp(new SourceTree(dir, "ui/Cog.java", source).path())
            ).methods().get("ui.$Cog$Definition.build(I)I"),
            Matchers.is(Selflessness.UNSOURCED)
        );
    }

    @Test
    void keepsLabelOfClassInDefaultPackage(@TempDir final Path dir) throws IOException {
        final String source = "final class Колышек { int drive(int x) { return x + 11; } }";
        final List<Path> jars = Collections.singletonList(new CompiledJar(dir, "Колышек", source).path());
        MatcherAssert.assertThat(
            "does not keep the label of a method of a class in the default package that has a production source",
            new SourcedMethods(
                new SelflessMethods(jars, Collections.emptyList(), "Колышек"),
                jars,
                new FakeApp(new SourceTree(dir, "Колышек.java", source).path())
            ).methods().get("Колышек.drive(I)I"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsClassWhoseFileLiesInAnotherPackageAsUnsourced(@TempDir final Path dir) throws IOException {
        final String source = "package uy; final class Gear { int spin(int x) { return x; } }";
        final List<Path> jars = Arrays.asList(
            new CompiledJar(dir, "uy/Gear", source).path(),
            new CompiledJar(dir, "uy/sub/Gear", "package uy.sub; final class Gear { int turn(int x) { return -x; } }").path()
        );
        MatcherAssert.assertThat(
            "does not label a class whose file name lies only in another package as unsourced",
            new SourcedMethods(
                new SelflessMethods(jars, Collections.emptyList(), "uy"),
                jars,
                new FakeApp(new SourceTree(dir, "uy/Gear.java", source).path())
            ).methods().get("uy.sub.Gear.turn(I)I"),
            Matchers.is(Selflessness.UNSOURCED)
        );
    }

    @Test
    void keepsOverriddenLabelOfMethodThatUnsourcedClassOverrides(@TempDir final Path dir) throws IOException {
        final String source = "package uf; public class Base { public int size(int x) { return x; } }";
        final Path base = new CompiledJar(dir, "uf/Base", source).path();
        final List<Path> jars = Arrays.asList(
            base,
            new CompiledJar(
                dir,
                "uf/Base_$proxy",
                "package uf; public final class Base_$proxy extends Base { private int n; @Override public int size(int x) { return this.n + x; } }",
                Collections.singletonList(base)
            ).path()
        );
        MatcherAssert.assertThat(
            "does not keep a method that a class without a production source overrides as overridden",
            new SourcedMethods(
                new SelflessMethods(jars, Collections.emptyList(), "uf"),
                jars,
                new FakeApp(new SourceTree(dir, "uf/Base.java", source).path())
            ).methods().get("uf.Base.size(I)I"),
            Matchers.is(Selflessness.OVERRIDDEN)
        );
    }

    @Test
    void rejectsLibraryWhoseClassesAllLackSource(@TempDir final Path dir) throws IOException {
        final List<Path> jars = Collections.singletonList(
            new CompiledJar(dir, "ug/Ось", "package ug; final class Ось { int roll(int x) { return x * 2; } }").path()
        );
        final SourcedMethods methods = new SourcedMethods(
            new SelflessMethods(jars, Collections.emptyList(), "ug"),
            jars,
            new FakeApp(new SourceTree(dir, "other/Thing.java", "package other; class Thing { }").path())
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            methods::methods,
            "does not reject a library whose production sources declare none of its classes"
        );
    }
}
