package filter.tex;

import filter.CSV;
import filter.claim.Claim;
import filter.workload.Profile;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * One number about the parts of the profiles that the study analyzes or leaves out,
 * found by its name, which refuses to exist while a library has no more calls than the
 * threshold, while a method falls into two claims, or while a group of packages that no
 * claim covers makes more calls than the threshold.
 */
public final class TexClaimNumber implements Tex {

    private final Iterable<? extends Claim> claims;

    private final Function<String, CSV> source;

    private final long threshold;

    private final String name;

    public TexClaimNumber(
        final Iterable<? extends Claim> claims,
        final Function<String, CSV> source,
        final long threshold,
        final String name
    ) {
        this.claims = claims;
        this.source = source;
        this.threshold = threshold;
        this.name = name;
    }

    @Override
    public String text() {
        final List<Claim> all = StreamSupport.stream(this.claims.spliterator(), false)
            .collect(Collectors.toList());
        final Map<String, Map<String, Long>> profiles = all.stream()
            .map(Claim::profile)
            .distinct()
            .collect(
                Collectors.toMap(
                    profile -> profile,
                    profile -> new Profile(this.source.apply(profile)).counts(),
                    (first, second) -> first,
                    LinkedHashMap::new
                )
            );
        final Map<Claim, Long> owned = new LinkedHashMap<>(0);
        all.forEach(claim -> owned.put(claim, 0L));
        final Map<String, Long> residual = new LinkedHashMap<>(0);
        profiles.forEach(
            (profile, counts) -> counts.forEach(
                (method, calls) -> {
                    final List<Claim> owners = all.stream()
                        .filter(claim -> claim.profile().equals(profile))
                        .filter(claim -> claim.covers(method))
                        .collect(Collectors.toList());
                    if (owners.size() > 1) {
                        throw new IllegalStateException(
                            String.format("The method %s of %s falls into %d claims", method, profile, owners.size())
                        );
                    }
                    if (owners.isEmpty()) {
                        residual.merge(
                            String.format("%s %s", profile, this.group(method)),
                            calls,
                            Long::sum
                        );
                    } else {
                        owned.merge(owners.get(0), calls, Long::sum);
                    }
                }
            )
        );
        owned.forEach(
            (claim, calls) -> {
                if ("library".equals(claim.kind()) && calls <= this.threshold) {
                    throw new IllegalStateException(
                        String.format("A library of %s makes %d calls, not more than %d", claim.profile(), calls, this.threshold)
                    );
                }
            }
        );
        residual.forEach(
            (group, calls) -> {
                if (calls > this.threshold) {
                    throw new IllegalStateException(
                        String.format("The packages %s make %d calls that no claim covers", group, calls)
                    );
                }
            }
        );
        final Function<String, Long> total = profile -> profiles.get(profile).values().stream()
            .mapToLong(Long::longValue).sum();
        final Function<String, String> dir = profile -> profile.split("/")[0];
        final Function<Long, String> count = calls -> String.format(Locale.ROOT, "%,d", calls);
        final Map<String, Map<String, Long>> kinds = new LinkedHashMap<>(0);
        owned.forEach(
            (claim, calls) -> kinds.computeIfAbsent(claim.kind(), kind -> new LinkedHashMap<>(0))
                .merge(claim.profile(), calls, Long::sum)
        );
        final Map<String, Supplier<String>> numbers = new LinkedHashMap<>(0);
        numbers.put("threshold", () -> count.apply(this.threshold));
        numbers.put(
            "smallest-library",
            () -> count.apply(
                owned.entrySet().stream()
                    .filter(entry -> "library".equals(entry.getKey().kind()))
                    .mapToLong(Map.Entry::getValue)
                    .min()
                    .getAsLong()
            )
        );
        numbers.put(
            "residual-max",
            () -> count.apply(residual.values().stream().mapToLong(Long::longValue).max().orElse(0L))
        );
        profiles.keySet().forEach(
            profile -> numbers.put(
                String.format("calls-%s", dir.apply(profile)),
                () -> count.apply(total.apply(profile))
            )
        );
        kinds.forEach(
            (kind, calls) -> {
                final double[] shares = calls.entrySet().stream()
                    .mapToDouble(entry -> 100.0 * entry.getValue() / total.apply(entry.getKey()))
                    .toArray();
                numbers.put(
                    String.format("%s-min", kind),
                    () -> this.brief(Arrays.stream(shares).min().getAsDouble())
                );
                numbers.put(
                    String.format("%s-max", kind),
                    () -> this.brief(Arrays.stream(shares).max().getAsDouble())
                );
                calls.forEach(
                    (profile, sum) -> {
                        numbers.put(
                            String.format("%s-%s", kind, dir.apply(profile)),
                            () -> this.brief(100.0 * sum / total.apply(profile))
                        );
                        numbers.put(
                            String.format("%s-%s-calls", kind, dir.apply(profile)),
                            () -> count.apply(sum)
                        );
                    }
                );
            }
        );
        if (!numbers.containsKey(this.name)) {
            throw new IllegalArgumentException(
                String.format("There is no number '%s' about the claims on the profiles", this.name)
            );
        }
        return String.format("%s%%%n", numbers.get(this.name).get());
    }

    private String group(final String method) {
        return Arrays.stream(method.split("\\(")[0].split("\\."))
            .limit(3)
            .collect(Collectors.joining("."));
    }

    private String brief(final double share) {
        return String.format(Locale.ROOT, "%.1f", share);
    }
}
