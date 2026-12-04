package filter;

import filter.app.AppGitHub;
import filter.csv.CSVLocal;
import filter.statistics.StatisticsCaseWithModifiers;
import java.io.IOException;
import java.nio.file.Paths;

/**
 * CSV profiling filter.
 * Application that generates a report by a CSV data which was received during profiling different
 * verification applications.
 * Just checks that profiling tool works as expected.
 */
public class FilterVerificationApplications {
    public static void main(final String[] args) throws IOException {
        new Report(
            args[1],
            new StatisticsCaseWithModifiers(
                "Verification Half",
                new CSVLocal(Paths.get(args[0]), "verification-half/method-list-cpu.csv"),
                new AppGitHub(
                    "https://github.com/volodya-lombrozo/cost-of-oop.git",
                    "main"
                ),
                "verification.half"
            ),
            new StatisticsCaseWithModifiers(
                "Verification Instance",
                new CSVLocal(Paths.get(args[0]), "verification-instance/method-list-cpu.csv"),
                new AppGitHub(
                    "https://github.com/volodya-lombrozo/cost-of-oop.git",
                    "main"
                ),
                "verification.instances"
            ),
            new StatisticsCaseWithModifiers(
                "Verification Statics",
                new CSVLocal(Paths.get(args[0]), "verification-static/method-list-cpu.csv"),
                new AppGitHub(
                    "https://github.com/volodya-lombrozo/cost-of-oop.git",
                    "main"
                ),
                "verification.statics"
            )
        ).make();
    }
}
