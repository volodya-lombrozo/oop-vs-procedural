package filter;

import filter.premise.Premises;
import java.nio.file.Paths;

/**
 * Command line entry that affirms every premise of the paper against the LaTeX fragments
 * that the build generated, and fails at the first premise that the numbers no longer
 * support.
 */
public final class PaperPremises {

    public static void main(final String[] args) {
        new Premises(Paths.get(args[0]), Paths.get(args[1])).affirm();
    }
}
