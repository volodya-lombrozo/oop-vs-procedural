package filter.statistics;

import filter.app.FakeApp;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class CodeTest {

    @Test
    void givesSourceOfAllocatedClass(@TempDir final Path dir) throws IOException {
        final String field = String.format("пол%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = String.join(
            "\n",
            "package ka;",
            "final class Fmt {",
            String.format("    private final int %s = 7;", field),
            "    int show() {",
            String.format("        return this.%s;", field),
            "    }",
            "}",
            "public final class Use {",
            "    int run() {",
            "        return new Fmt().show();",
            "    }",
            "}"
        );
        MatcherAssert.assertThat(
            "does not give the source of the class whose object the site allocates",
            new Code(
                Collections.singletonList(new CompiledJar(dir, "ka/Use", source).path()),
                new FakeApp(new SourceTree(dir, "ka/Use.java", source).path())
            ).type("ka.Fmt"),
            Matchers.is(
                Optional.of(
                    String.join(
                        "\n",
                        "final class Fmt {",
                        String.format("    private final int %s = 7;", field),
                        "    int show() {",
                        String.format("        return this.%s;", field),
                        "    }",
                        "}"
                    )
                )
            )
        );
    }

    @Test
    void givesSourceOfNestedClassWithoutItsOuterClass(@TempDir final Path dir) throws IOException {
        final String method = String.format("outer%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = String.join(
            "\n",
            "package kb;",
            "public final class Use {",
            "    static final class Pad {",
            "        String wrap(String s) {",
            "            return s;",
            "        }",
            "    }",
            String.format("    String %s(String s) {", method),
            "        return new Pad().wrap(s);",
            "    }",
            "}"
        );
        MatcherAssert.assertThat(
            "does not leave the outer class out of the source of a nested class",
            new Code(
                Collections.singletonList(new CompiledJar(dir, "kb/Use", source).path()),
                new FakeApp(new SourceTree(dir, "kb/Use.java", source).path())
            ).type("kb.Use$Pad").get(),
            Matchers.not(Matchers.containsString(method))
        );
    }

    @Test
    void givesSourceOfAnonymousClass(@TempDir final Path dir) throws IOException {
        final String text = String.format("слово%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = String.join(
            "\n",
            "package kc;",
            "public final class Use {",
            "    Object run() {",
            "        return new Object() {",
            "            @Override",
            "            public String toString() {",
            String.format("                return \"%s\";", text),
            "            }",
            "        };",
            "    }",
            "}"
        );
        MatcherAssert.assertThat(
            "does not give the lines of the body of an anonymous class, without its enclosing method, as its source",
            new Code(
                Collections.singletonList(new CompiledJar(dir, "kc/Use", source).path()),
                new FakeApp(new SourceTree(dir, "kc/Use.java", source).path())
            ).type("kc.Use$1").get(),
            Matchers.allOf(Matchers.containsString(text), Matchers.not(Matchers.containsString("Object run()")))
        );
    }

    @Test
    void givesNothingForClassWithoutSource(@TempDir final Path dir) throws IOException {
        final String source = "package kd; public final class Use { int run() { return 1; } }";
        MatcherAssert.assertThat(
            "gives a source for a class whose file the sources do not hold",
            new Code(
                Collections.singletonList(new CompiledJar(dir, "kd/Use", source).path()),
                new FakeApp(new SourceTree(dir, "other/Use.java", source).path())
            ).type("kd.Use"),
            Matchers.is(Optional.empty())
        );
    }

    @Test
    void givesNothingForClassOutsideJars(@TempDir final Path dir) throws IOException {
        final String source = "package ke; public final class Use { int run() { return 1; } }";
        MatcherAssert.assertThat(
            "gives a source for a class that no JAR of the library compiles",
            new Code(
                Collections.singletonList(new CompiledJar(dir, "ke/Use", source).path()),
                new FakeApp(new SourceTree(dir, "ke/Use.java", source).path())
            ).type(String.format("ke.Gone%d", ThreadLocalRandom.current().nextInt(1, 100_000))),
            Matchers.is(Optional.empty())
        );
    }

    @Test
    void givesMethodThatAllocatesObject(@TempDir final Path dir) throws IOException {
        final String name = String.format("run%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = String.join(
            "\n",
            "package kf;",
            "final class Fmt {",
            "    int show() {",
            "        return 1;",
            "    }",
            "}",
            "public final class Use {",
            "    int other() {",
            "        return 2;",
            "    }",
            "    /** Shows one. */",
            String.format("    int %s() {", name),
            "        return new Fmt().show();",
            "    }",
            "}"
        );
        MatcherAssert.assertThat(
            "does not give the method that allocates the object, with its comment, and nothing else",
            new Code(
                Collections.singletonList(new CompiledJar(dir, "kf/Use", source).path()),
                new FakeApp(new SourceTree(dir, "kf/Use.java", source).path())
            ).allocation("kf.Use", String.format("%s()I", name), "kf.Fmt"),
            Matchers.is(
                Optional.of(
                    String.join(
                        "\n",
                        "    /** Shows one. */",
                        String.format("    int %s() {", name),
                        "        return new Fmt().show();",
                        "    }"
                    )
                )
            )
        );
    }

    @Test
    void givesEnclosingMethodOfLambdaThatAllocatesObject(@TempDir final Path dir) throws IOException {
        final String name = String.format("each%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = String.join(
            "\n",
            "package kg;",
            "import java.util.function.Supplier;",
            "final class Fmt {",
            "}",
            "public final class Use {",
            String.format("    Supplier<Object> %s() {", name),
            "        return () -> new Fmt();",
            "    }",
            "}"
        );
        MatcherAssert.assertThat(
            "does not give the method that holds the lambda which allocates the object",
            new Code(
                Collections.singletonList(new CompiledJar(dir, "kg/Use", source).path()),
                new FakeApp(new SourceTree(dir, "kg/Use.java", source).path())
            ).allocation("kg.Use", String.format("lambda$%s$0()Ljava/lang/Object;", name), "kg.Fmt").get(),
            Matchers.containsString(String.format("Supplier<Object> %s() {", name))
        );
    }

    @Test
    void givesFieldThatAllocatesObjectInStaticInitializer(@TempDir final Path dir) throws IOException {
        final String name = String.format("ONE%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = String.join(
            "\n",
            "package kh;",
            "final class Fmt {",
            "}",
            "public final class Use {",
            "    static final int TWO = 2;",
            String.format("    static final Fmt %s = new Fmt();", name),
            "}"
        );
        MatcherAssert.assertThat(
            "does not give the field whose initializer allocates the object",
            new Code(
                Collections.singletonList(new CompiledJar(dir, "kh/Use", source).path()),
                new FakeApp(new SourceTree(dir, "kh/Use.java", source).path())
            ).allocation("kh.Use", "<clinit>()V", "kh.Fmt"),
            Matchers.is(Optional.of(String.format("    static final Fmt %s = new Fmt();", name)))
        );
    }

    @Test
    void givesNothingForMethodThatDoesNotAllocateClass(@TempDir final Path dir) throws IOException {
        final String source = String.join(
            "\n",
            "package ki;",
            "final class Fmt {",
            "}",
            "public final class Use {",
            "    Object run() {",
            "        return new Object();",
            "    }",
            "}"
        );
        MatcherAssert.assertThat(
            "gives a source for a method whose bytecode does not allocate the class",
            new Code(
                Collections.singletonList(new CompiledJar(dir, "ki/Use", source).path()),
                new FakeApp(new SourceTree(dir, "ki/Use.java", source).path())
            ).allocation("ki.Use", "run()Ljava/lang/Object;", "ki.Fmt"),
            Matchers.is(Optional.empty())
        );
    }

    @Test
    void givesNothingForClassWhoseTailTwoModulesShare(@TempDir final Path dir) throws IOException {
        final String name = String.format("Foo%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = String.join(
            "\n",
            "package org.x;",
            String.format("public final class %s {", name),
            "    int show() {",
            "        return 5;",
            "    }",
            "}"
        );
        final Path root = Files.createTempDirectory(dir, "modules");
        this.write(
            root.resolve(String.format("a-mod/src/main/java/org/x/%s.java", name)),
            String.join(
                "\n",
                "package org.x;",
                "final class Bar {",
                "    int other() {",
                "        return 6;",
                "    }",
                "}"
            )
        );
        this.write(root.resolve(String.format("b-mod/src/main/java/org/x/%s.java", name)), source);
        MatcherAssert.assertThat(
            "gives a source for a class whose file two modules hold under the same tail",
            new Code(
                Collections.singletonList(new CompiledJar(dir, String.format("org/x/%s", name), source).path()),
                new FakeApp(root)
            ).type(String.format("org.x.%s", name)),
            Matchers.is(Optional.empty())
        );
    }

    @Test
    void givesNothingForClassOfDefaultPackageFromFileOfAnotherPackage(@TempDir final Path dir) throws IOException {
        final String name = String.format("Sol%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = String.join(
            "\n",
            String.format("public final class %s {", name),
            "    int show() {",
            "        return 8;",
            "    }",
            "}"
        );
        MatcherAssert.assertThat(
            "gives a source for a class of the default package from a file of another package",
            new Code(
                Collections.singletonList(new CompiledJar(dir, name, source).path()),
                new FakeApp(
                    new SourceTree(
                        dir,
                        String.format("org/y/%s.java", name),
                        String.format("package org.y; %s", source)
                    ).path()
                )
            ).type(name),
            Matchers.is(Optional.empty())
        );
    }

    @Test
    void givesNothingForFileThatDeclaresAnotherClass(@TempDir final Path dir) throws IOException {
        final String name = String.format("Kit%d", ThreadLocalRandom.current().nextInt(1, 100_000));
        final String source = String.join(
            "\n",
            "package kj;",
            String.format("public final class %s {", name),
            "    int show() {",
            "        return 9;",
            "    }",
            "}"
        );
        MatcherAssert.assertThat(
            "gives a source for a class from a file that does not declare it",
            new Code(
                Collections.singletonList(new CompiledJar(dir, String.format("kj/%s", name), source).path()),
                new FakeApp(
                    new SourceTree(
                        dir,
                        String.format("kj/%s.java", name),
                        String.join(
                            "\n",
                            "package kj;",
                            "final class Other {",
                            "    int show() {",
                            "        return 9;",
                            "    }",
                            "}"
                        )
                    ).path()
                )
            ).type(String.format("kj.%s", name)),
            Matchers.is(Optional.empty())
        );
    }

    private void write(final Path file, final String source) throws IOException {
        Files.createDirectories(file.getParent());
        Files.write(file, source.getBytes(StandardCharsets.UTF_8));
    }
}
