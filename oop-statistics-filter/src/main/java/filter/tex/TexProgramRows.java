package filter.tex;

import filter.program.Program;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Macro with rows of the table that shows, per program, its code, its origin, and the
 * libraries whose calls we analyzed in it, which are those of its libraries that the study
 * keeps.
 */
public final class TexProgramRows implements Tex {

    private final Iterable<? extends Program> programs;

    private final Iterable<Library> kept;

    public TexProgramRows(final Iterable<? extends Program> programs, final Iterable<Library> kept) {
        this.programs = programs;
        this.kept = kept;
    }

    @Override
    public String text() {
        final List<String> names = StreamSupport.stream(this.kept.spliterator(), false)
            .map(Library::name)
            .collect(Collectors.toList());
        return StreamSupport.stream(this.programs.spliterator(), false)
            .map(
                program -> {
                    final List<String> libraries = program.libraries().stream()
                        .filter(names::contains)
                        .collect(Collectors.toList());
                    if (libraries.isEmpty()) {
                        throw new IllegalStateException(
                            String.format("The study keeps no library of the program %s", program.code())
                        );
                    }
                    return String.format(
                        "%s & %s & %s \\\\%n",
                        program.code(),
                        program.description(),
                        String.join(", ", libraries)
                    );
                }
            )
            .collect(Collectors.joining("", "\\newcommand{\\programRows}{%\n", "}\n"));
    }
}
