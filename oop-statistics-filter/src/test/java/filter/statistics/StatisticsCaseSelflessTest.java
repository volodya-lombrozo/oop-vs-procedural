package filter.statistics;

import java.io.StringReader;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class StatisticsCaseSelflessTest {

    @Test
    void countsDeclaredSelflessMethods() {
        final int count = ThreadLocalRandom.current().nextInt(1, 50);
        final Map<String, Selflessness> methods = IntStream.range(0, count).boxed().collect(
            Collectors.toMap(index -> String.format("ре.Ось.m%d()V", index), index -> Selflessness.SELFLESS)
        );
        methods.put("ре.Ось.spin()V", Selflessness.BOUND);
        MatcherAssert.assertThat(
            "does not count the declared methods that never use their object",
            new StatisticsCaseSelfless(
                "Ось 1.0",
                () -> new StringReader("class,method,descriptor,calls\n"),
                methods,
                "ре"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Declared Selfless=%d", count))
        );
    }

    @Test
    void sharesSelflessMethodsAmongInstanceMethods() {
        final Map<String, Selflessness> methods = new HashMap<>(0);
        methods.put("fa.Gear.turn()V", Selflessness.SELFLESS);
        methods.put("fa.Gear.grip()V", Selflessness.BOUND);
        methods.put("fa.Gear.toString()Ljava/lang/String;", Selflessness.OVERRIDING);
        methods.put("fa.Gear.hook()V", Selflessness.OVERRIDDEN);
        methods.put("fa.Gear.lost()V", Selflessness.UNRESOLVED);
        MatcherAssert.assertThat(
            "does not share the selfless methods among all instance methods with a body",
            new StatisticsCaseSelfless(
                "Gear 2.0",
                () -> new StringReader("class,method,descriptor,calls\n"),
                methods,
                "fa"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Declared Selfless, %=20.0000")
        );
    }

    @Test
    void countsExecutedCallsOfSelflessMethods() {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        final Map<String, Selflessness> methods = new HashMap<>(0);
        methods.put("fb.Mill.grind(I)I", Selflessness.SELFLESS);
        methods.put("fb.Mill.load()V", Selflessness.BOUND);
        MatcherAssert.assertThat(
            "does not count the executed calls that reach methods that never use their object",
            new StatisticsCaseSelfless(
                "Mill 3.1",
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "class,method,descriptor,calls%nfb.Mill,grind,(I)I,%d%nfb.Mill,load,()V,%d%n",
                        count,
                        ThreadLocalRandom.current().nextInt(1, 100_000)
                    )
                ),
                methods,
                "fb"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Executed Selfless=%d", count))
        );
    }

    @Test
    void sharesSelflessCallsAmongAllCallsOfLibrary() {
        final Map<String, Selflessness> methods = new HashMap<>(0);
        methods.put("fc.Kiln.fire()V", Selflessness.SELFLESS);
        MatcherAssert.assertThat(
            "does not share the selfless calls among all calls of the library, the unmatched ones and constructors included",
            new StatisticsCaseSelfless(
                "Kiln 0.3",
                () -> new StringReader(
                    "class,method,descriptor,calls\nfc.Kiln,fire,()V,1\nfc.Kiln,<init>,()V,2\nfc.Kiln$$Lambda,run,()V,5\nzz.Other,fire,()V,40\n"
                ),
                methods,
                "fc"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Executed Selfless, %=12.5000")
        );
    }

    @Test
    void countsCallsOfUnresolvedMethodsApart() {
        final int count = ThreadLocalRandom.current().nextInt(1, 100_000);
        final Map<String, Selflessness> methods = new HashMap<>(0);
        methods.put("fd.Loom.weave()V", Selflessness.UNRESOLVED);
        MatcherAssert.assertThat(
            "does not count the executed calls of methods whose ancestors are missing apart",
            new StatisticsCaseSelfless(
                "Loom 7.7",
                () -> new StringReader(
                    String.format(Locale.ROOT, "class,method,descriptor,calls%nfd.Loom,weave,()V,%d%n", count)
                ),
                methods,
                "fd"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Executed Unresolved=%d", count))
        );
    }

    @Test
    void sharesUnresolvedMethodsAmongInstanceMethods() {
        final Map<String, Selflessness> methods = new HashMap<>(0);
        methods.put("fe.Reel.spin()V", Selflessness.UNRESOLVED);
        methods.put("fe.Reel.wind()V", Selflessness.BOUND);
        methods.put("fe.Reel.cast()V", Selflessness.SELFLESS);
        methods.put("fe.Reel.drag()V", Selflessness.OVERRIDING);
        MatcherAssert.assertThat(
            "does not share the methods whose ancestors are missing among all instance methods with a body",
            new StatisticsCaseSelfless(
                "Reel 4.2",
                () -> new StringReader("class,method,descriptor,calls\n"),
                methods,
                "fe"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Declared Unresolved, %=25.0000")
        );
    }

    @Test
    void sharesUnresolvedCallsAmongAllCallsOfLibrary() {
        final Map<String, Selflessness> methods = new HashMap<>(0);
        methods.put("ff.Øyne.blink()V", Selflessness.UNRESOLVED);
        MatcherAssert.assertThat(
            "does not share the calls of methods whose ancestors are missing among all calls of the library",
            new StatisticsCaseSelfless(
                "Øyne 0.9",
                () -> new StringReader(
                    "class,method,descriptor,calls\nff.Øyne,blink,()V,3\nff.Øyne,<init>,()V,7\nff.Øyne$$Lambda,run,()V,30\nzz.Other,blink,()V,90\n"
                ),
                methods,
                "ff"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Executed Unresolved, %=7.5000")
        );
    }

    @Test
    void countsDeclaredInnerMethodsApart() {
        final int count = ThreadLocalRandom.current().nextInt(1, 50);
        final Map<String, Selflessness> methods = IntStream.range(0, count).boxed().collect(
            Collectors.toMap(index -> String.format("fg.Vat$1.m%d()V", index), index -> Selflessness.INNER)
        );
        methods.put("fg.Vat.stir()V", Selflessness.SELFLESS);
        MatcherAssert.assertThat(
            "does not count the declared methods of inner classes before Java 16 apart",
            new StatisticsCaseSelfless(
                "Vat 5.4",
                () -> new StringReader("class,method,descriptor,calls\n"),
                methods,
                "fg"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Declared Inner=%d", count))
        );
    }

    @Test
    void countsDeclaredHookMethodsApart() {
        final int count = ThreadLocalRandom.current().nextInt(1, 50);
        final Map<String, Selflessness> methods = IntStream.range(0, count).boxed().collect(
            Collectors.toMap(index -> String.format("fh.Жар%d.readResolve()Ljava/lang/Object;", index), index -> Selflessness.HOOK)
        );
        methods.put("fh.Жар.melt()V", Selflessness.SELFLESS);
        MatcherAssert.assertThat(
            "does not count the declared hooks of serialization apart",
            new StatisticsCaseSelfless(
                "Жар 0.9",
                () -> new StringReader("class,method,descriptor,calls\n"),
                methods,
                "fh"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Declared Hook=%d", count))
        );
    }

    @Test
    void countsDeclaredUnsourcedMethodsApart() {
        final int count = ThreadLocalRandom.current().nextInt(1, 50);
        final Map<String, Selflessness> methods = IntStream.range(0, count).boxed().collect(
            Collectors.toMap(index -> String.format("fi.Лог_$logger.m%d$str()Ljava/lang/String;", index), index -> Selflessness.UNSOURCED)
        );
        methods.put("fi.Лог.warn()V", Selflessness.SELFLESS);
        MatcherAssert.assertThat(
            "does not count the declared methods of classes without a production source apart",
            new StatisticsCaseSelfless(
                "Лог 1.3",
                () -> new StringReader("class,method,descriptor,calls\n"),
                methods,
                "fi"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem(String.format("Declared Unsourced=%d", count))
        );
    }

    @Test
    void leavesUnsourcedMethodsOutOfInstanceMethods() {
        final int count = ThreadLocalRandom.current().nextInt(1, 50);
        final Map<String, Selflessness> methods = IntStream.range(0, count).boxed().collect(
            Collectors.toMap(index -> String.format("fj.Gen%d.make()V", index), index -> Selflessness.UNSOURCED)
        );
        methods.put("fj.Hand.cut()V", Selflessness.SELFLESS);
        methods.put("fj.Hand.hold()V", Selflessness.BOUND);
        MatcherAssert.assertThat(
            "counts the methods of classes without a production source among the instance methods",
            new StatisticsCaseSelfless(
                "Hand 2.8",
                () -> new StringReader("class,method,descriptor,calls\n"),
                methods,
                "fj"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Declared Instance=2")
        );
    }

    @Test
    void sharesSelflessMethodsAmongSourcedInstanceMethods() {
        final Map<String, Selflessness> methods = IntStream.range(0, ThreadLocalRandom.current().nextInt(1, 50)).boxed().collect(
            Collectors.toMap(index -> String.format("fk.Jaxb%d.value()I", index), index -> Selflessness.UNSOURCED)
        );
        methods.put("fk.Pen.ink()V", Selflessness.SELFLESS);
        methods.put("fk.Pen.cap()V", Selflessness.BOUND);
        methods.put("fk.Pen.nib()V", Selflessness.BOUND);
        methods.put("fk.Pen.clip()V", Selflessness.BOUND);
        MatcherAssert.assertThat(
            "does not share the selfless methods among the instance methods of classes with a production source",
            new StatisticsCaseSelfless(
                "Pen 6.1",
                () -> new StringReader("class,method,descriptor,calls\n"),
                methods,
                "fk"
            ).cells().stream()
                .map(cell -> String.format("%s=%s", cell.header(), cell.value()))
                .collect(Collectors.toList()),
            Matchers.hasItem("Declared Selfless, %=25.0000")
        );
    }
}
