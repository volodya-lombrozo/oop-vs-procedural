package example;

import java.util.ArrayList;
import java.util.List;

/**
 * The bytecode of a program as a LaTeX listing of the paper, made from the output of javap:
 * without constructors and qualified names, and with only the body of a loop, where a
 * method has one.
 */
public final class Figure {

    private final String javap;

    public Figure(final String javap) {
        this.javap = javap;
    }

    public String text() {
        final StringBuilder out = new StringBuilder("\\begin{ffcode}\n");
        final List<String> method = new ArrayList<>(0);
        String type = "";
        for (final String raw : this.javap.split("\n")) {
            final String line = this.plain(raw);
            if (raw.isBlank() || raw.startsWith("Compiled from") || "Code:".equals(line)) {
                continue;
            }
            if (raw.matches("\\s+\\d+: .*")) {
                method.add(line);
                continue;
            }
            this.flush(method, type, out);
            if ("}".equals(line)) {
                continue;
            }
            if (raw.startsWith(" ")) {
                if (line.contains("(")) {
                    method.add(line);
                } else {
                    out.append(' ').append(line).append('\n');
                }
            } else {
                type = line.replaceAll(".*\\b(?:class|interface) (\\w+).*", "$1");
                out.append(line.replaceAll("\\s*\\{$", "")).append('\n');
            }
        }
        this.flush(method, type, out);
        return out.append("\\end{ffcode}\n").toString();
    }

    private void flush(final List<String> method, final String type, final StringBuilder out) {
        if (!method.isEmpty()
            && !method.get(0).replaceAll("\\(.*", "").replaceAll(".* ", "").equals(type)) {
            out.append(' ').append(method.get(0)).append('\n');
            int first = 1;
            int last = method.size();
            for (int idx = 1; idx < method.size(); ++idx) {
                if (method.get(idx).matches("\\d+: iinc .*")) {
                    last = idx;
                }
            }
            if (last < method.size()) {
                for (int idx = last - 1; idx > 0; --idx) {
                    if (method.get(idx).matches("\\d+: if_.*")) {
                        first = idx + 1;
                    }
                }
            }
            method.subList(first, last).forEach(
                instruction -> out.append("  ").append(instruction).append('\n')
            );
        }
        method.clear();
    }

    private String plain(final String raw) {
        return raw.trim()
            .replaceAll("\\s+", " ")
            .replaceAll("(?:[a-z][a-z0-9_]*/)+(?:[A-Z]\\w*\\$)?", "")
            .replaceAll("(?:[a-z][a-z0-9_]*\\.)+(?=[A-Z])(?:[A-Z]\\w*\\$)?", "");
    }
}
