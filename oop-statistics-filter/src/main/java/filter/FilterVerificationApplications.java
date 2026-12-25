package filter;

import filter.csv.CSVLocal;
import filter.statistics.StatisticsCaseWithModifiers;
import filter.statistics.UnsourcedClasses;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;

/**
 * CSV profiling filter.
 * Application that generates a report from one traced run of each verification application,
 * found in the directory of runs, whose JARs are in the directory given as the third argument
 * and whose sources are in the directory given as the fourth.
 * Just checks that the agent and the matching work as expected.
 */
public class FilterVerificationApplications {
    public static void main(final String[] args) throws IOException {
        final List<Path> half = Collections.singletonList(Paths.get(args[2], "verification-half.jar"));
        final List<Path> instances = Collections.singletonList(Paths.get(args[2], "verification-instances.jar"));
        final List<Path> statics = Collections.singletonList(Paths.get(args[2], "verification-statics.jar"));
        new Report(
            args[1],
            new StatisticsCaseWithModifiers(
                "Verification Half",
                new CSVLocal(Paths.get(args[0]), "verification-half/traced-1.methods.csv"),
                half,
                new UnsourcedClasses(half, Paths.get(args[3])).names(),
                "verification.half"
            ),
            new StatisticsCaseWithModifiers(
                "Verification Instance",
                new CSVLocal(Paths.get(args[0]), "verification-instances/traced-1.methods.csv"),
                instances,
                new UnsourcedClasses(instances, Paths.get(args[3])).names(),
                "verification.instances"
            ),
            new StatisticsCaseWithModifiers(
                "Verification Statics",
                new CSVLocal(Paths.get(args[0]), "verification-statics/traced-1.methods.csv"),
                statics,
                new UnsourcedClasses(statics, Paths.get(args[3])).names(),
                "verification.statics"
            )
        ).make();
    }
}
