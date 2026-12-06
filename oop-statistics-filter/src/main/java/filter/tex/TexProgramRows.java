package filter.tex;

import filter.program.Program;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Macro with rows of the table that shows, per program, its code, its origin, and the
 * libraries whose calls we analyzed in it.
 */
public final class TexProgramRows implements Tex {

    private final Iterable<? extends Program> programs;

    public TexProgramRows(final Iterable<? extends Program> programs) {
        this.programs = programs;
    }

    @Override
    public String text() {
        return StreamSupport.stream(this.programs.spliterator(), false)
            .map(
                program -> String.format(
                    "%s & %s & %s \\\\%n",
                    program.code(),
                    program.description(),
                    String.join(", ", program.libraries())
                )
            )
            .collect(Collectors.joining("", "\\newcommand{\\programRows}{%\n", "}\n"));
    }
}
