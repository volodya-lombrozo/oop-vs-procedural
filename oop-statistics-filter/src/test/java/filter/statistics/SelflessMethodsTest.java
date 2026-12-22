package filter.statistics;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class SelflessMethodsTest {

    @Test
    void labelsInstanceMethodThatNeverLoadsThisAsSelfless(@TempDir final Path dir) throws IOException {
        final String name = String.format("join%d", ThreadLocalRandom.current().nextInt(1, 1000));
        MatcherAssert.assertThat(
            "does not label an instance method that never loads this as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "ёж/Шов",
                        String.format(
                            "package ёж; public final class Шов { public String %s(String a, String b) { return a + \",\" + b; } }",
                            name
                        )
                    ).path()
                ),
                Collections.emptyList(),
                "ёж"
            ).methods().get(String.format("ёж.Шов.%s(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", name)),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsMethodThatReadsFieldAsBound(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label an instance method that reads a field of its object as bound",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qa/Jug",
                        "package qa; final class Jug { private int water = 7; int pour() { return this.water; } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qa"
            ).methods().get("qa.Jug.pour()I"),
            Matchers.is(Selflessness.BOUND)
        );
    }

    @Test
    void labelsSynchronizedMethodAsBound(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a synchronized method, which locks its object, as bound",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qb/Lock",
                        "package qb; final class Lock { synchronized int tick(int x) { return x + 1; } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qb"
            ).methods().get("qb.Lock.tick(I)I"),
            Matchers.is(Selflessness.BOUND)
        );
    }

    @Test
    void leavesOutStaticMethods(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not leave out a static method",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qc/Sum",
                        "package qc; final class Sum { static int add(int a, int b) { return a + b; } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qc"
            ).methods(),
            Matchers.not(Matchers.hasKey("qc.Sum.add(II)I"))
        );
    }

    @Test
    void leavesOutConstructors(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not leave out a constructor that never loads this",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qd/Box",
                        "package qd; final class Box { Box(int size) { } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qd"
            ).methods(),
            Matchers.not(Matchers.hasKey("qd.Box.<init>(I)V"))
        );
    }

    @Test
    void leavesOutAbstractMethods(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not leave out an abstract method, which has no body",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qe/Shape",
                        "package qe; abstract class Shape { abstract double area(double side); }"
                    ).path()
                ),
                Collections.emptyList(),
                "qe"
            ).methods(),
            Matchers.not(Matchers.hasKey("qe.Shape.area(D)D"))
        );
    }

    @Test
    void leavesOutLambdaBodies(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not leave out the synthetic method of a lambda",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qf/Lamp",
                        "package qf; final class Lamp { private int glow = 3; Runnable on() { return () -> System.out.println(this.glow); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qf"
            ).methods().keySet(),
            Matchers.everyItem(Matchers.not(Matchers.containsString("lambda$")))
        );
    }

    @Test
    void leavesOutClassesOfOtherLibraries(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not leave out the methods of classes outside the packages of the library",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qg/shaded/Pipe",
                        "package qg.shaded; public final class Pipe { public int flow(int x) { return x; } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qg.own"
            ).methods(),
            Matchers.anEmptyMap()
        );
    }

    @Test
    void labelsImplementationOfJdkInterfaceAsOverriding(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method that implements an interface of the JDK as overriding",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qh/Job",
                        "package qh; final class Job implements Runnable { public void run() { System.out.println(1); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qh"
            ).methods().get("qh.Job.run()V"),
            Matchers.is(Selflessness.OVERRIDING)
        );
    }

    @Test
    void labelsOverrideOfObjectMethodAsOverriding(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method that overrides a method of Object as overriding",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qi/Tag",
                        "package qi; final class Tag { @Override public String toString() { return \"tag\"; } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qi"
            ).methods().get("qi.Tag.toString()Ljava/lang/String;"),
            Matchers.is(Selflessness.OVERRIDING)
        );
    }

    @Test
    void labelsGenericImplementationAsOverriding(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method that implements a generic interface through a bridge as overriding",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qj/Rank",
                        "package qj; final class Rank implements Comparable<Rank> { public int compareTo(Rank other) { return 0; } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qj"
            ).methods().get("qj.Rank.compareTo(Lqj/Rank;)I"),
            Matchers.is(Selflessness.OVERRIDING)
        );
    }

    @Test
    void labelsOverrideOfSuperclassInDependencyAsOverriding(@TempDir final Path dir) throws IOException {
        final Path base = new CompiledJar(
            dir,
            "qk/dep/Base",
            "package qk.dep; public class Base { public int size(int x) { return x * 2; } }"
        ).path();
        MatcherAssert.assertThat(
            "does not label a method that overrides a method of a superclass in a dependency as overriding",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qk/own/Sub",
                        "package qk.own; public final class Sub extends qk.dep.Base { @Override public int size(int x) { return x; } }",
                        Collections.singletonList(base)
                    ).path()
                ),
                Collections.singletonList(base),
                "qk.own"
            ).methods().get("qk.own.Sub.size(I)I"),
            Matchers.is(Selflessness.OVERRIDING)
        );
    }

    @Test
    void labelsMethodUnderMissingSuperclassAsUnresolved(@TempDir final Path dir) throws IOException {
        final Path base = new CompiledJar(
            dir,
            "ql/dep/Base",
            "package ql.dep; public class Base { public int size(int x) { return x * 2; } }"
        ).path();
        MatcherAssert.assertThat(
            "does not label a method whose superclass no JAR holds as unresolved",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "ql/own/Sub",
                        "package ql.own; public final class Sub extends ql.dep.Base { public int half(int x) { return x / 2; } }",
                        Collections.singletonList(base)
                    ).path()
                ),
                Collections.emptyList(),
                "ql.own"
            ).methods().get("ql.own.Sub.half(I)I"),
            Matchers.is(Selflessness.UNRESOLVED)
        );
    }

    @Test
    void labelsPrivateMethodUnderMissingSuperclassAsSelfless(@TempDir final Path dir) throws IOException {
        final Path base = new CompiledJar(
            dir,
            "qm/dep/Base",
            "package qm.dep; public class Base { }"
        ).path();
        MatcherAssert.assertThat(
            "does not label a private method, which overrides nothing, as selfless under a missing superclass",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qm/own/Sub",
                        "package qm.own; public final class Sub extends qm.dep.Base { private int half(int x) { return x / 2; } }",
                        Collections.singletonList(base)
                    ).path()
                ),
                Collections.emptyList(),
                "qm.own"
            ).methods().get("qm.own.Sub.half(I)I"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsPackagePrivateNamesakeInOtherPackageAsSelfless(@TempDir final Path dir) throws IOException {
        final Path base = new CompiledJar(
            dir,
            "qn/dep/Base",
            "package qn.dep; public class Base { int size(int x) { return x * 2; } }"
        ).path();
        MatcherAssert.assertThat(
            "does not label a method as selfless when its namesake in a superclass of another package is package-private",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qn/own/Sub",
                        "package qn.own; public final class Sub extends qn.dep.Base { int size(int x) { return x; } }",
                        Collections.singletonList(base)
                    ).path()
                ),
                Collections.singletonList(base),
                "qn.own"
            ).methods().get("qn.own.Sub.size(I)I"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsMethodThatSubclassOverridesAsOverridden(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method that a class of the library overrides as overridden",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qo/Hook",
                        "package qo; class Hook { boolean on() { return false; } static final class Live extends Hook { private final boolean flag = true; @Override boolean on() { return this.flag; } } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qo"
            ).methods().get("qo.Hook.on()Z"),
            Matchers.is(Selflessness.OVERRIDDEN)
        );
    }

    @Test
    void labelsMethodThatGenericSubclassOverridesAsOverridden(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method that a generic subclass overrides through a bridge as overridden",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qp/Sink",
                        "package qp; class Sink<T> { void put(T item) { } static final class Words extends Sink<String> { private int all; @Override void put(String item) { this.all += item.length(); } } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qp"
            ).methods().get("qp.Sink.put(Ljava/lang/Object;)V"),
            Matchers.is(Selflessness.OVERRIDDEN)
        );
    }

    @Test
    void labelsInheritedImplementationOfInterfaceAsOverridden(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method that a subclass inherits to implement an interface as overridden",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qq/Base",
                        "package qq; class Base { public int size() { return 1; } } interface Sized { int size(); } final class Kid extends Base implements Sized { }"
                    ).path()
                ),
                Collections.emptyList(),
                "qq"
            ).methods().get("qq.Base.size()I"),
            Matchers.is(Selflessness.OVERRIDDEN)
        );
    }

    @Test
    void labelsImplementationThatDeepSubclassInheritsForDeepInterfaceAsOverridden(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method that a grandchild inherits to implement a superinterface of its interface as overridden",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qr/Root",
                        "package qr; class Root { public long weight(int scale) { return scale * 3L; } } class Mid extends Root { } interface Heavy { long weight(int scale); } interface Load extends Heavy { } final class Leaf extends Mid implements Load { }"
                    ).path()
                ),
                Collections.emptyList(),
                "qr"
            ).methods().get("qr.Root.weight(I)J"),
            Matchers.is(Selflessness.OVERRIDDEN)
        );
    }

    @Test
    void labelsCovariantImplementationThatSubclassInheritsThroughBridgeAsOverridden(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method that a bridge of a subclass calls to implement a generic interface as overridden",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qs/Cup",
                        "package qs; class Cup { public String brew() { return \"tea\"; } } class Mug extends Cup { } interface Pot<T> { T brew(); } final class Kettle extends Mug implements Pot<String> { }"
                    ).path()
                ),
                Collections.emptyList(),
                "qs"
            ).methods().get("qs.Cup.brew()Ljava/lang/String;"),
            Matchers.is(Selflessness.OVERRIDDEN)
        );
    }

    @Test
    void labelsInheritedMethodThatNoInterfaceDeclaresAsSelfless(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label an inherited method that no interface of the subclass declares as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qt/Coin",
                        "package qt; class Coin { public int flip(int seed) { return seed % 2; } } final class Penny extends Coin implements Runnable { public void run() { System.out.println(7); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qt"
            ).methods().get("qt.Coin.flip(I)I"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsDefaultMethodThatNeverLoadsThisAsSelfless(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a default method of an interface that never loads this as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qu/Face",
                        "package qu; interface Face { default int one() { return 41 + 1; } }"
                    ).path()
                ),
                Collections.emptyList(),
                "qu"
            ).methods().get("qu.Face.one()I"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsMethodThatSubclassInheritsUnderMissingInterfaceAsUnresolved(@TempDir final Path dir) throws IOException {
        final Path face = new CompiledJar(
            dir,
            "qv/dep/Sized",
            "package qv.dep; public interface Sized { int size(); }"
        ).path();
        MatcherAssert.assertThat(
            "does not label a method that a subclass inherits under an interface that no JAR holds as unresolved",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qv/own/Base",
                        "package qv.own; class Base { public int size() { return 5; } } final class Kid extends Base implements qv.dep.Sized { }",
                        Collections.singletonList(face)
                    ).path()
                ),
                Collections.emptyList(),
                "qv.own"
            ).methods().get("qv.own.Base.size()I"),
            Matchers.is(Selflessness.UNRESOLVED)
        );
    }

    @Test
    void labelsMethodThatPublicSubclassInheritsThroughVisibilityBridgeAsSelfless(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method that a public subclass inherits from a package-private superclass as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qw/Shown",
                        "package qw; abstract class Hidden { public int size() { return 3; } } public class Shown extends Hidden { }"
                    ).path()
                ),
                Collections.emptyList(),
                "qw"
            ).methods().get("qw.Hidden.size()I"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsMethodThatPublicSubclassInheritsThroughVisibilityBridgeForInterfaceAsOverridden(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method that a public subclass inherits from a package-private superclass to implement an interface as overridden",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qx/Shown",
                        "package qx; interface Sized { int size(); } abstract class Hidden { public int size() { return 9; } } public class Shown extends Hidden implements Sized { }"
                    ).path()
                ),
                Collections.emptyList(),
                "qx"
            ).methods().get("qx.Hidden.size()I"),
            Matchers.is(Selflessness.OVERRIDDEN)
        );
    }

    @Test
    void labelsMethodThatPublicSubclassInheritsThroughVisibilityBridgeUnderMissingInterfaceAsUnresolved(@TempDir final Path dir) throws IOException {
        final Path face = new CompiledJar(
            dir,
            "qy/dep/Sized",
            "package qy.dep; public interface Sized { int size(); }"
        ).path();
        MatcherAssert.assertThat(
            "does not label a method that a public subclass inherits through a visibility bridge under an interface that no JAR holds as unresolved",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "qy/own/Shown",
                        "package qy.own; abstract class Hidden { public int size() { return 4; } } public class Shown extends Hidden implements qy.dep.Sized { }",
                        Collections.singletonList(face)
                    ).path()
                ),
                Collections.emptyList(),
                "qy.own"
            ).methods().get("qy.own.Hidden.size()I"),
            Matchers.is(Selflessness.UNRESOLVED)
        );
    }

    @Test
    void labelsPrivateMethodOfAnonymousClassBeforeJavaSixteenAsInner(@TempDir final Path dir) throws IOException {
        final String name = String.format("twice%d", ThreadLocalRandom.current().nextInt(1, 1000));
        MatcherAssert.assertThat(
            "does not label a private method of an anonymous class compiled for Java 11 as inner",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "ra/Пуск",
                        String.format(
                            "package ra; final class Пуск { Runnable job() { return new Runnable() { private int %s(int x) { return x * 2; } public void run() { System.out.println(this.%s(3)); } }; } }",
                            name, name
                        ),
                        "--release", "11"
                    ).path()
                ),
                Collections.emptyList(),
                "ra"
            ).methods().get(String.format("ra.Пуск$1.%s(I)I", name)),
            Matchers.is(Selflessness.INNER)
        );
    }

    @Test
    void labelsMethodOfMemberInnerClassBeforeJavaSixteenAsInner(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method of a member inner class compiled for Java 11 that never loads this as inner",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "rb/Hull",
                        "package rb; final class Hull { final class Deck { int planks(int rows) { return rows * 9; } } }",
                        "--release", "11"
                    ).path()
                ),
                Collections.emptyList(),
                "rb"
            ).methods().get("rb.Hull$Deck.planks(I)I"),
            Matchers.is(Selflessness.INNER)
        );
    }

    @Test
    void labelsMethodOfLocalClassBeforeJavaSixteenAsInner(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method of a local class in a static method compiled for Java 11 as inner",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "rc/Farm",
                        "package rc; final class Farm { static Object barn() { final class Barn { int hay(int bales) { return bales + 4; } } return new Barn(); } }",
                        "--release", "11"
                    ).path()
                ),
                Collections.emptyList(),
                "rc"
            ).methods().get("rc.Farm$1Barn.hay(I)I"),
            Matchers.is(Selflessness.INNER)
        );
    }

    @Test
    void labelsMethodOfStaticNestedClassBeforeJavaSixteenAsSelfless(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method of a static nested class compiled for Java 11 that never loads this as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "rd/Dock",
                        "package rd; final class Dock { static final class Pier { int posts(int span) { return span / 3; } } }",
                        "--release", "11"
                    ).path()
                ),
                Collections.emptyList(),
                "rd"
            ).methods().get("rd.Dock$Pier.posts(I)I"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsPrivateMethodOfAnonymousClassFromJavaSixteenAsSelfless(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a private method of an anonymous class compiled for Java 17 as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "re/Fuse",
                        "package re; final class Fuse { Runnable job() { return new Runnable() { private int half(int x) { return x / 2; } public void run() { System.out.println(this.half(8)); } }; } }",
                        "--release", "17"
                    ).path()
                ),
                Collections.emptyList(),
                "re"
            ).methods().get("re.Fuse$1.half(I)I"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsMethodOfAnonymousClassFlaggedStaticBeforeJavaSixteenAsInner(@TempDir final Path dir) throws IOException {
        final String name = String.format("triple%d", ThreadLocalRandom.current().nextInt(1, 1000));
        MatcherAssert.assertThat(
            "does not label a method of an anonymous class compiled for Java 8 with the static flag as inner",
            new SelflessMethods(
                Collections.singletonList(new LegacyAnonymousJar(dir, "rf/Мост$1", name).path()),
                Collections.emptyList(),
                "rf"
            ).methods().get(String.format("rf.Мост$1.%s(I)I", name)),
            Matchers.is(Selflessness.INNER)
        );
    }

    @Test
    void labelsMethodOfInnerClassUnderMissingAncestorBeforeJavaSixteenAsInner(@TempDir final Path dir) throws IOException {
        final Path base = new CompiledJar(
            dir,
            "rg/dep/Base",
            "package rg.dep; public class Base { }"
        ).path();
        MatcherAssert.assertThat(
            "does not label a method of an inner class compiled for Java 11 under an ancestor that no JAR holds as inner",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "rg/own/Shed",
                        "package rg.own; final class Shed { final class Rack extends rg.dep.Base { public int hooks(int width) { return width * 2; } } }",
                        "--release", "11", "-cp", base.toString()
                    ).path()
                ),
                Collections.emptyList(),
                "rg.own"
            ).methods().get("rg.own.Shed$Rack.hooks(I)I"),
            Matchers.is(Selflessness.INNER)
        );
    }

    @Test
    void labelsOverridingMethodOfAnonymousClassBeforeJavaSixteenAsOverriding(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a method of an anonymous class compiled for Java 11 that implements an interface as overriding",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "rh/Bell",
                        "package rh; final class Bell { Runnable ring() { return new Runnable() { public void run() { System.out.println(5); } }; } }",
                        "--release", "11"
                    ).path()
                ),
                Collections.emptyList(),
                "rh"
            ).methods().get("rh.Bell$1.run()V"),
            Matchers.is(Selflessness.OVERRIDING)
        );
    }

    @Test
    void labelsReadResolveOfSerializableClassAsHook(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label the readResolve method of a serializable class that never loads this as a hook",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sa/Один",
                        String.format(
                            "package sa; final class Один implements java.io.Serializable { static final Один ONE = new Один(); private Object readResolve() { System.out.println(%d); return ONE; } }",
                            ThreadLocalRandom.current().nextInt(1, 1000)
                        )
                    ).path()
                ),
                Collections.emptyList(),
                "sa"
            ).methods().get("sa.Один.readResolve()Ljava/lang/Object;"),
            Matchers.is(Selflessness.HOOK)
        );
    }

    @Test
    void labelsWriteReplaceOfSerializableClassAsHook(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label the protected writeReplace method of a serializable class that never loads this as a hook",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sb/Proxy",
                        String.format(
                            "package sb; class Proxy implements java.io.Serializable { protected Object writeReplace() { return Integer.valueOf(%d); } }",
                            ThreadLocalRandom.current().nextInt(1, 1000)
                        )
                    ).path()
                ),
                Collections.emptyList(),
                "sb"
            ).methods().get("sb.Proxy.writeReplace()Ljava/lang/Object;"),
            Matchers.is(Selflessness.HOOK)
        );
    }

    @Test
    void labelsPrivateWriteObjectOfSerializableClassAsHook(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label the private writeObject method of a serializable class that never loads this as a hook",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sc/Tape",
                        "package sc; final class Tape implements java.io.Serializable { private void writeObject(java.io.ObjectOutputStream out) throws java.io.IOException { out.defaultWriteObject(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "sc"
            ).methods().get("sc.Tape.writeObject(Ljava/io/ObjectOutputStream;)V"),
            Matchers.is(Selflessness.HOOK)
        );
    }

    @Test
    void labelsPrivateReadObjectOfSerializableClassAsHook(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label the private readObject method of a serializable class that only throws as a hook",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sd/Seal",
                        String.format(
                            "package sd; final class Seal implements java.io.Serializable { private void readObject(java.io.ObjectInputStream in) throws java.io.InvalidObjectException { throw new java.io.InvalidObjectException(\"proxy %d\"); } }",
                            ThreadLocalRandom.current().nextInt(1, 1000)
                        )
                    ).path()
                ),
                Collections.emptyList(),
                "sd"
            ).methods().get("sd.Seal.readObject(Ljava/io/ObjectInputStream;)V"),
            Matchers.is(Selflessness.HOOK)
        );
    }

    @Test
    void labelsPrivateReadObjectNoDataOfSerializableClassAsHook(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label the private readObjectNoData method of a serializable class that only throws as a hook",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "se/Blank",
                        String.format(
                            "package se; final class Blank implements java.io.Serializable { private void readObjectNoData() throws java.io.InvalidObjectException { throw new java.io.InvalidObjectException(\"stream %d\"); } }",
                            ThreadLocalRandom.current().nextInt(1, 1000)
                        )
                    ).path()
                ),
                Collections.emptyList(),
                "se"
            ).methods().get("se.Blank.readObjectNoData()V"),
            Matchers.is(Selflessness.HOOK)
        );
    }

    @Test
    void labelsReadResolveOfClassSerializableThroughAncestorAsHook(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label the readResolve method of a class that is serializable through an ancestor as a hook",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sf/Leaf",
                        String.format(
                            "package sf; interface Trunk extends java.io.Serializable { } class Branch implements Trunk { } final class Leaf extends Branch { Object readResolve() { return Integer.valueOf(%d); } }",
                            ThreadLocalRandom.current().nextInt(1, 1000)
                        )
                    ).path()
                ),
                Collections.emptyList(),
                "sf"
            ).methods().get("sf.Leaf.readResolve()Ljava/lang/Object;"),
            Matchers.is(Selflessness.HOOK)
        );
    }

    @Test
    void labelsReadResolveOfExternalizableClassAsHook(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label the readResolve method of an externalizable class that never loads this as a hook",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sg/Ext",
                        String.format(
                            "package sg; public final class Ext implements java.io.Externalizable { private int v; public void writeExternal(java.io.ObjectOutput out) throws java.io.IOException { out.writeInt(this.v); } public void readExternal(java.io.ObjectInput in) throws java.io.IOException { this.v = in.readInt(); } private Object readResolve() { return Integer.valueOf(%d); } }",
                            ThreadLocalRandom.current().nextInt(1, 1000)
                        )
                    ).path()
                ),
                Collections.emptyList(),
                "sg"
            ).methods().get("sg.Ext.readResolve()Ljava/lang/Object;"),
            Matchers.is(Selflessness.HOOK)
        );
    }

    @Test
    void labelsPrivateReadObjectOfExternalizableClassAsSelfless(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label the private readObject method of an externalizable class, which serialization never calls, as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sh/Ext",
                        "package sh; public final class Ext implements java.io.Externalizable { private int v; public void writeExternal(java.io.ObjectOutput out) throws java.io.IOException { out.writeInt(this.v); } public void readExternal(java.io.ObjectInput in) throws java.io.IOException { this.v = in.readInt(); } private void readObject(java.io.ObjectInputStream in) throws java.io.InvalidObjectException { throw new java.io.InvalidObjectException(\"never\"); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "sh"
            ).methods().get("sh.Ext.readObject(Ljava/io/ObjectInputStream;)V"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsPrivateReadObjectOfRecordAsSelfless(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label the private readObject method of a record, which serialization never calls, as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "si/Pair",
                        "package si; record Pair(int left, int right) implements java.io.Serializable { private void readObject(java.io.ObjectInputStream in) throws java.io.InvalidObjectException { throw new java.io.InvalidObjectException(\"never\"); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "si"
            ).methods().get("si.Pair.readObject(Ljava/io/ObjectInputStream;)V"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsReadResolveOfEnumAsSelfless(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label the readResolve method of an enum, which serialization never calls, as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sj/Tone",
                        String.format(
                            "package sj; enum Tone { LOW; Object readResolve() { return Integer.valueOf(%d); } }",
                            ThreadLocalRandom.current().nextInt(1, 1000)
                        )
                    ).path()
                ),
                Collections.emptyList(),
                "sj"
            ).methods().get("sj.Tone.readResolve()Ljava/lang/Object;"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsReadResolveOfClassThatIsNotSerializableAsSelfless(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label the readResolve method of a class that is not serializable as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sk/Plain",
                        String.format(
                            "package sk; final class Plain { private Object readResolve() { return Integer.valueOf(%d); } }",
                            ThreadLocalRandom.current().nextInt(1, 1000)
                        )
                    ).path()
                ),
                Collections.emptyList(),
                "sk"
            ).methods().get("sk.Plain.readResolve()Ljava/lang/Object;"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsReadResolveWithAnotherDescriptorAsSelfless(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a readResolve method that returns its own class instead of Object as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sl/Coin",
                        "package sl; final class Coin implements java.io.Serializable { static final Coin HEAD = new Coin(); private Coin readResolve() { return HEAD; } }"
                    ).path()
                ),
                Collections.emptyList(),
                "sl"
            ).methods().get("sl.Coin.readResolve()Lsl/Coin;"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsWriteObjectThatIsNotPrivateAsSelfless(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a writeObject method that is not private, which serialization never calls, as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sm/Open",
                        "package sm; final class Open implements java.io.Serializable { void writeObject(java.io.ObjectOutputStream out) throws java.io.IOException { out.defaultWriteObject(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "sm"
            ).methods().get("sm.Open.writeObject(Ljava/io/ObjectOutputStream;)V"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsReadResolveOfInterfaceAsSelfless(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a default readResolve method of a serializable interface, which serialization never calls, as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sn/Face",
                        String.format(
                            "package sn; public interface Face extends java.io.Serializable { default Object readResolve() { return Integer.valueOf(%d); } }",
                            ThreadLocalRandom.current().nextInt(1, 1000)
                        )
                    ).path()
                ),
                Collections.emptyList(),
                "sn"
            ).methods().get("sn.Face.readResolve()Ljava/lang/Object;"),
            Matchers.is(Selflessness.SELFLESS)
        );
    }

    @Test
    void labelsReadResolveThatLoadsThisAsBound(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a readResolve method that reads a field of its object as bound",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "so/Name",
                        "package so; final class Name implements java.io.Serializable { private String text = \"x\"; private Object readResolve() { return this.text.intern(); } }"
                    ).path()
                ),
                Collections.emptyList(),
                "so"
            ).methods().get("so.Name.readResolve()Ljava/lang/Object;"),
            Matchers.is(Selflessness.BOUND)
        );
    }

    @Test
    void labelsReadResolveThatOverridesAnotherAsOverriding(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label a readResolve method that overrides the one of its superclass as overriding",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sp/Kid",
                        "package sp; class Mom implements java.io.Serializable { protected Object readResolve() { return \"mom\"; } } final class Kid extends Mom { @Override protected Object readResolve() { return \"kid\"; } }"
                    ).path()
                ),
                Collections.emptyList(),
                "sp"
            ).methods().get("sp.Kid.readResolve()Ljava/lang/Object;"),
            Matchers.is(Selflessness.OVERRIDING)
        );
    }

    @Test
    void labelsReadResolveOfAnonymousClassBeforeJavaSixteenAsHook(@TempDir final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "does not label the readResolve method of a serializable anonymous class compiled for Java 11 as a hook",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sq/Kit",
                        "package sq; final class Kit { Object make() { return new java.io.Serializable() { private Object readResolve() { return \"kit\"; } }; } }",
                        "--release", "11"
                    ).path()
                ),
                Collections.emptyList(),
                "sq"
            ).methods().get("sq.Kit$1.readResolve()Ljava/lang/Object;"),
            Matchers.is(Selflessness.HOOK)
        );
    }

    @Test
    void labelsPrivateReadObjectUnderMissingAncestorAsUnresolved(@TempDir final Path dir) throws IOException {
        final Path base = new CompiledJar(
            dir,
            "sr/dep/Base",
            "package sr.dep; public class Base implements java.io.Serializable { }"
        ).path();
        MatcherAssert.assertThat(
            "does not label the private readObject method of a class under an ancestor that no JAR holds as unresolved",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "sr/own/Rest",
                        "package sr.own; final class Rest extends sr.dep.Base { private void readObject(java.io.ObjectInputStream in) throws java.io.InvalidObjectException { throw new java.io.InvalidObjectException(\"lost\"); } }",
                        "--release", "17", "-cp", base.toString()
                    ).path()
                ),
                Collections.emptyList(),
                "sr.own"
            ).methods().get("sr.own.Rest.readObject(Ljava/io/ObjectInputStream;)V"),
            Matchers.is(Selflessness.UNRESOLVED)
        );
    }

    @Test
    void labelsMethodOfNestedEnumBeforeJavaSixteenAsSelfless(@TempDir final Path dir) throws IOException {
        final String name = String.format("depth%d", ThreadLocalRandom.current().nextInt(1, 1000));
        MatcherAssert.assertThat(
            "does not label a method of an enum nested in a class compiled for Java 11, which is implicitly static, as selfless",
            new SelflessMethods(
                Collections.singletonList(
                    new CompiledJar(
                        dir,
                        "ss/Sea",
                        String.format(
                            "package ss; final class Sea { enum Tide { LOW; int %s(int x) { return x + 2; } } }",
                            name
                        ),
                        "--release", "11"
                    ).path()
                ),
                Collections.emptyList(),
                "ss"
            ).methods().get(String.format("ss.Sea$Tide.%s(I)I", name)),
            Matchers.is(Selflessness.SELFLESS)
        );
    }
}
