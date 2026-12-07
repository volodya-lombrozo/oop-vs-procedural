package agent;

import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TransformationTest {

    @Test
    void leavesClassesOfBootstrapLoaderAlone() {
        MatcherAssert.assertThat(
            "does not leave a class of the bootstrap loader alone",
            new Transformation(visitor -> new ProbedClass(visitor, new Sites())).transform(null, "java/lang/Thing", null, null, new byte[] {1, 2, 3}),
            Matchers.nullValue()
        );
    }
}
