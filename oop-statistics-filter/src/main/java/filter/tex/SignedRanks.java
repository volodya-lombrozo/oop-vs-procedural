package filter.tex;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The exact Wilcoxon signed-rank test of paired differences: the probability that differences
 * drawn around zero give a sum of ranks, on either side, at least as far from balance as
 * these differences do.
 * The exact count holds only while no difference is zero and no two of them have the same
 * size, so the test rejects such differences.
 */
final class SignedRanks {

    private final Collection<Double> differences;

    SignedRanks(final Collection<Double> differences) {
        this.differences = differences;
    }

    double probability() {
        final List<Double> sizes = this.differences.stream()
            .map(Math::abs)
            .sorted()
            .collect(Collectors.toList());
        if (sizes.contains(0.0) || new HashSet<>(sizes).size() != sizes.size()) {
            throw new IllegalArgumentException(
                String.format(
                    "The exact signed-rank test cannot rank zero or tied differences among %d of them",
                    sizes.size()
                )
            );
        }
        final int total = sizes.size() * (sizes.size() + 1) / 2;
        final int positive = this.differences.stream()
            .filter(difference -> difference > 0)
            .mapToInt(difference -> sizes.indexOf(difference) + 1)
            .sum();
        final double[] ways = new double[total + 1];
        ways[0] = 1;
        for (int rank = 1; rank <= sizes.size(); ++rank) {
            for (int sum = total; sum >= rank; --sum) {
                ways[sum] += ways[sum - rank];
            }
        }
        return Math.min(
            1.0,
            2 * Arrays.stream(ways, 0, Math.min(positive, total - positive) + 1).sum()
                / Math.pow(2, sizes.size())
        );
    }
}
