package filter;

import filter.csv.CSVLocal;
import filter.statistics.StatisticsCaseWithModifiers;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.Collections;

/**
 * CSV profiling filter.
 * Application that generates a report by a CSV data which was received during profiling different
 * verification applications, whose JARs are in the directory given as the third argument.
 * Just checks that profiling tool works as expected.
 */
public class FilterVerificationApplications {
    public static void main(final String[] args) throws IOException {
        new Report(
            args[1],
            new StatisticsCaseWithModifiers(
                "Verification Half",
                new CSVLocal(Paths.get(args[0]), "verification-half/method-list-cpu.csv"),
                Collections.singletonList(Paths.get(args[2], "verification-half.jar")),
                "verification.half"
            ),
            new StatisticsCaseWithModifiers(
                "Verification Instance",
                new CSVLocal(Paths.get(args[0]), "verification-instance/method-list-cpu.csv"),
                Collections.singletonList(Paths.get(args[2], "verification-instances.jar")),
                "verification.instances"
            ),
            new StatisticsCaseWithModifiers(
                "Verification Statics",
                new CSVLocal(Paths.get(args[0]), "verification-static/method-list-cpu.csv"),
                Collections.singletonList(Paths.get(args[2], "verification-statics.jar")),
                "verification.statics"
            )
        ).make();
    }
}
