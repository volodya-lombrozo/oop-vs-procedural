package filter.tex;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The numbers on which the answers of the paper rest, as they would be if the study kept
 * only the libraries above some floor of distinct methods: how many libraries stay, the
 * mean static share of their declarations, in how many of them static methods outnumber all
 * other declarations, the mean and the largest static share of their executed calls, in how
 * many of them static methods run more often and less often than their declarations suggest, the
 * probability of the signed-rank test of these differences, in how many of the well resolved
 * libraries the call sites hold the whole difference and in how many there is one, and the
 * largest megamorphic share of a library.
 * Each number comes from the object that prints it for the text of the paper, so that the
 * numbers under the floor of the study repeat the paper.
 */
public final class Answers {

    private final Iterable<Library> declared;

    private final Iterable<Library> executed;

    private final Iterable<Library> sites;

    private final Iterable<Library> dispatch;

    public Answers(
        final Iterable<Library> declared,
        final Iterable<Library> executed,
        final Iterable<Library> sites,
        final Iterable<Library> dispatch
    ) {
        this.declared = declared;
        this.executed = executed;
        this.sites = sites;
        this.dispatch = dispatch;
    }

    public Map<String, String> under(final long methods) {
        final Floor floor = new Floor(this.executed, methods);
        final List<Library> sources = floor.kept(this.declared);
        final List<Library> runs = floor.kept();
        final List<Library> places = floor.kept(this.sites);
        final Map<String, Tex> numbers = new LinkedHashMap<>(0);
        numbers.put("libraries", new TexNumber(runs, "libraries-count"));
        numbers.put("declared", new TexDeclaredNumber(sources, runs, "declared-static-mean"));
        numbers.put("majority", new TexDeclaredNumber(sources, runs, "declared-static-majority"));
        numbers.put("executed", new TexNumber(runs, "mean-static"));
        numbers.put("top", new TexNumber(runs, "max-static"));
        numbers.put("busier", new TexDeclaredNumber(sources, runs, "declared-busier"));
        numbers.put("quieter", new TexDeclaredNumber(sources, runs, "declared-quieter"));
        numbers.put("probability", new TexDeclaredNumber(sources, runs, "declared-difference-probability"));
        numbers.put("cover", new TexSitesNumber(sources, runs, places, "sites-covered-cover"));
        numbers.put("busy", new TexSitesNumber(sources, runs, places, "sites-covered-busy"));
        numbers.put(
            "megamorphic",
            new TexShareNumber(floor.kept(this.dispatch), "dispatch", "dispatch-megamorphic-calls-max")
        );
        final Map<String, String> answers = new LinkedHashMap<>(0);
        numbers.forEach((name, tex) -> answers.put(name, tex.text().replaceAll("%\\R$", "")));
        return answers;
    }
}
