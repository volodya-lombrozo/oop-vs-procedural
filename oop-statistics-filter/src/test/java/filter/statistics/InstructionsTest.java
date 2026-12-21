package filter.statistics;

import java.util.concurrent.ThreadLocalRandom;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;

final class InstructionsTest {

    @Test
    void seesNoThisInLoadOfOtherLocal() {
        final Instructions body = new Instructions();
        body.visitVarInsn(Opcodes.ALOAD, ThreadLocalRandom.current().nextInt(1, 200));
        MatcherAssert.assertThat(
            "sees this in a load of a local variable other than zero",
            body.self(),
            Matchers.is(false)
        );
    }

    @Test
    void seesThisInLoadOfLocalZero() {
        final Instructions body = new Instructions();
        body.visitVarInsn(Opcodes.ALOAD, 0);
        MatcherAssert.assertThat(
            "does not see this in a load of local variable zero",
            body.self(),
            Matchers.is(true)
        );
    }

    @Test
    void namesInvokedMethodByOwnerNameAndDescriptor() {
        final Instructions body = new Instructions();
        body.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "ъх/Ёрш", "plug", "(I)Ljava/lang/String;", false);
        MatcherAssert.assertThat(
            "does not name an invoked method by its owner, its name, and its descriptor",
            body.invoked(),
            Matchers.contains("ъх/Ёрш.plug(I)Ljava/lang/String;")
        );
    }
}
