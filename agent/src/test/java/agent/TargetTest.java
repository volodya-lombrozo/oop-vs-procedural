package agent;

import agent.fixture.Cat;
import agent.fixture.Plain;
import agent.fixture.Square;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class TargetTest {

    @Test
    void namesSuperclassThatDeclaresInheritedMethod() {
        MatcherAssert.assertThat(
            "does not name the superclass that declares an inherited method",
            new Target(Cat.class, "sound()Ljava/lang/String;").name(),
            Matchers.equalTo("agent.fixture.Animal")
        );
    }

    @Test
    void namesClassThatImplementsMethod() {
        MatcherAssert.assertThat(
            "does not name the receiver class that implements a method",
            new Target(Square.class, "area(J)J").name(),
            Matchers.equalTo("agent.fixture.Square")
        );
    }

    @Test
    void namesInterfaceThatGivesDefaultMethod() {
        MatcherAssert.assertThat(
            "does not name the interface whose default method a receiver class runs",
            new Target(Plain.class, "title()Ljava/lang/String;").name(),
            Matchers.equalTo("agent.fixture.Named")
        );
    }

    @Test
    void marksMethodThatNoClassDeclares() {
        MatcherAssert.assertThat(
            "does not mark a method that no class of the hierarchy declares",
            new Target(Cat.class, "absent()V").name(),
            Matchers.equalTo("?")
        );
    }
}
