package filter.csv;

import java.io.StringReader;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

final class ParsedCSVRowTest {

    @Test
    void cutsSignatureOfNativeMethodBeforeItsSourceFile() {
        final String name = String.format("read%d", ThreadLocalRandom.current().nextInt(1, 1000));
        MatcherAssert.assertThat(
            "does not cut the signature of a native method before its source file",
            new CSVRows(
                () -> new StringReader(
                    String.format(
                        Locale.ROOT,
                        "\"Method\",\"Time (ms)\",\"Avg. Time (ms)\",\"Own Time (ms)\",\"Count\"%n\"сад.Груша$Ветка.%s(Груша$Лист, byte[][]) Груша.java (native)\",\"1\",\"1\",\"0\",\"7\"%n",
                        name
                    )
                ),
                new String[] {"сад"}
            ).toSet().stream().map(ParsedCSVRow::signature).collect(Collectors.toList()),
            Matchers.contains(String.format("сад.Груша$Ветка.%s(Груша$Лист, byte[][])", name))
        );
    }
}
