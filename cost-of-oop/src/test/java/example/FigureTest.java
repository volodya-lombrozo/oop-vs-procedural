package example;

import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class FigureTest {

    @Test
    void keepsOnlyBodyOfLoop() {
        MatcherAssert.assertThat(
            "does not cut the method with a loop down to the body of the loop",
            new Figure(
                String.join(
                    "\n",
                    "public class qux.Wbz {",
                    "  static int run();",
                    "    Code:",
                    "       0: iconst_0",
                    "       7: if_icmpge     26",
                    "      12: invokestatic  #8                  // Method bob:(I)I",
                    "      20: iinc          1, 1",
                    "      23: goto          4",
                    "}"
                )
            ).text(),
            Matchers.equalTo(
                "\\begin{ffcode}\npublic class Wbz\n static int run();\n  12: invokestatic #8 // Method bob:(I)I\n\\end{ffcode}\n"
            )
        );
    }

    @Test
    void dropsConstructors() {
        MatcherAssert.assertThat(
            "does not drop the constructor of a nested class",
            new Figure(
                String.join(
                    "\n",
                    "class qux.Zum$Kip implements qux.Zum$Yel {",
                    "  qux.Zum$Kip(int);",
                    "    Code:",
                    "       0: aload_0",
                    "       1: invokespecial #1                  // Method java/lang/Object.\"<init>\":()V",
                    "  public int total();",
                    "    Code:",
                    "       0: aload_0",
                    "       4: ireturn",
                    "}"
                )
            ).text(),
            Matchers.not(Matchers.containsString("<init>"))
        );
    }

    @Test
    void stripsPackagesAndOuterClasses() {
        MatcherAssert.assertThat(
            "does not strip packages and outer classes from a descriptor",
            new Figure(
                String.join(
                    "\n",
                    "class qux.Zum$Kip implements qux.Zum$Yel {",
                    "  private qux.Zum$Yel t;",
                    "  public int total();",
                    "    Code:",
                    "       1: getfield      #7                  // Field t:Lqux/Zum$Yel;",
                    "}"
                )
            ).text(),
            Matchers.containsString("class Kip implements Yel\n private Yel t;\n public int total();\n  1: getfield #7 // Field t:LYel;\n")
        );
    }
}
