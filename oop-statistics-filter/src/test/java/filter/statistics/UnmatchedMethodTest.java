package filter.statistics;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class UnmatchedMethodTest {

    @Test
    void explainsMethodOfClassThatDerbyCompilesFromStatement() {
        MatcherAssert.assertThat(
            "does not explain a method of a class that Derby compiles from an SQL statement",
            new UnmatchedMethod(
                String.format(
                    Locale.ROOT,
                    "org.apache.derby.exe.ac%xx%04xx%04xx%04xx%x.e0()Ljava/lang/Object;",
                    ThreadLocalRandom.current().nextInt(1, Integer.MAX_VALUE),
                    ThreadLocalRandom.current().nextInt(0, 0x10000),
                    ThreadLocalRandom.current().nextInt(0, 0x10000),
                    ThreadLocalRandom.current().nextInt(0, 0x10000),
                    ThreadLocalRandom.current().nextLong(0, Long.MAX_VALUE)
                )
            ).modifiers().isStray(),
            Matchers.is(false)
        );
    }

    @Test
    void explainsConstructorOfClassThatDerbyCompilesFromStatement() {
        MatcherAssert.assertThat(
            "does not explain the constructor of a class that Derby compiles from an SQL statement",
            new UnmatchedMethod("org.apache.derby.exe.ac582f8014x01a2x5fedx6efcx00001eb53fc01.<init>()V")
                .modifiers().isStray(),
            Matchers.is(false)
        );
    }

    @Test
    void leavesMethodOfProxyStray() {
        MatcherAssert.assertThat(
            "explains a method of a proxy, which belongs to no library and must not reach the methods of one",
            new UnmatchedMethod(
                String.format(
                    Locale.ROOT,
                    "org.springframework.core.$Proxy%d.getRawType()Ljava/lang/reflect/Type;",
                    ThreadLocalRandom.current().nextInt(0, 100_000)
                )
            ).modifiers().isStray(),
            Matchers.is(true)
        );
    }

    @Test
    void keepsExplainedMethodNotFound() {
        MatcherAssert.assertThat(
            "does not keep a method of a class that Derby compiles among the methods that no JAR compiles",
            new UnmatchedMethod("org.apache.derby.exe.ac7d1e4a09x0b3fx91c2x0aa7x00002f81c6d55.e3()Ljava/lang/Object;")
                .modifiers().isNotFound(),
            Matchers.is(true)
        );
    }

    @Test
    void keepsStrayMethodNotFound() {
        MatcherAssert.assertThat(
            "does not keep a method of an ordinary class among the methods that no JAR compiles",
            new UnmatchedMethod("ĉu.Tilia.bloom(I)V").modifiers().isNotFound(),
            Matchers.is(true)
        );
    }

    @Test
    void leavesMethodOfDerbyClassWithWordForNameStray() {
        MatcherAssert.assertThat(
            "explains a method of a class of Derby whose name is a word, not a generated number",
            new UnmatchedMethod("org.apache.derby.exe.acceded.run()V").modifiers().isStray(),
            Matchers.is(true)
        );
    }

    @Test
    void leavesMethodOfClassInSiblingPackageOfDerbyStray() {
        MatcherAssert.assertThat(
            "explains a method of a class in a package that only starts like that of generated classes",
            new UnmatchedMethod("org.apache.derby.exec.ac582f8014x01a2x5fedx6efcx00001eb53fc00.e0()Ljava/lang/Object;")
                .modifiers().isStray(),
            Matchers.is(true)
        );
    }

    @Test
    void leavesMethodOfClassBelowPackageOfGeneratedClassesStray() {
        MatcherAssert.assertThat(
            "explains a method of a class in a subpackage of the package of generated classes",
            new UnmatchedMethod("org.apache.derby.exe.sub.ac582f8014x01a2x5fedx6efcx00001eb53fc00.e0()Ljava/lang/Object;")
                .modifiers().isStray(),
            Matchers.is(true)
        );
    }

    @Test
    void leavesMethodOfClassNestedInGeneratedClassOfDerbyStray() {
        MatcherAssert.assertThat(
            "explains a method of a class whose name only starts like that of a generated class",
            new UnmatchedMethod("org.apache.derby.exe.ac582f8014x01a2x5fedx6efcx00001eb53fc00$Real.run()V")
                .modifiers().isStray(),
            Matchers.is(true)
        );
    }

    @Test
    void leavesMethodOfDerbyClassWithExtraNumberStray() {
        MatcherAssert.assertThat(
            "explains a method of a class of Derby whose name joins six numbers, not five",
            new UnmatchedMethod(
                String.format(
                    Locale.ROOT,
                    "org.apache.derby.exe.ac582f8014x01a2x5fedx6efcx00001eb53fc00x%x.e0()Ljava/lang/Object;",
                    ThreadLocalRandom.current().nextInt(0, Integer.MAX_VALUE)
                )
            ).modifiers().isStray(),
            Matchers.is(true)
        );
    }

    @Test
    void leavesMethodOfDerbyClassWithLetterOutsideNumbersStray() {
        MatcherAssert.assertThat(
            "explains a method of a class of Derby whose name holds a letter that no hexadecimal number has",
            new UnmatchedMethod("org.apache.derby.exe.acq2f8014x01a2x5fedx6efcx00001eb53fc00.e0()Ljava/lang/Object;")
                .modifiers().isStray(),
            Matchers.is(true)
        );
    }

    @Test
    void rejectsMethodWithoutClass() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            new UnmatchedMethod("metodo()V")::modifiers,
            "does not reject a method that names no class"
        );
    }

    @Test
    void rejectsTextThatNamesNoMethod() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            new UnmatchedMethod("ĉi tie ne estas metodo")::modifiers,
            "does not reject a text that names no method of a class"
        );
    }
}
