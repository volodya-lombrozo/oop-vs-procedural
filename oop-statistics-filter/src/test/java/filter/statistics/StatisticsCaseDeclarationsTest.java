package filter.statistics;

import filter.app.FakeApp;
import filter.csv.Sheet;
import filter.tex.Libraries;
import filter.tex.TexDeclaredRows;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class StatisticsCaseDeclarationsTest {

    @Test
    void namesSharesThatTableOfDeclarationsFinds(@TempDir final Path dir) throws IOException {
        Files.write(
            Files.createDirectories(dir.resolve("core/src/main/java/ru/žuk")).resolve("Ёж.java"),
            String.join(
                "\n",
                "package ru.žuk;",
                "final class Ёж {",
                "  Ёж() { }",
                "  Ёж(int x) { }",
                "  static int a() { return 1; }",
                "  static int b() { return 2; }",
                "  static int c() { return 3; }",
                "  private int d() { return 4; }",
                "  int e() { return 5; }",
                "  int f() { return 6; }",
                "  int g() { return 7; }",
                "  int h() { return 8; }",
                "  int i() { return 9; }",
                "}"
            ).getBytes(StandardCharsets.UTF_8)
        );
        MatcherAssert.assertThat(
            "does not name its shares as the table of declarations asks for them",
            new TexDeclaredRows(
                new Libraries(new Sheet(new StatisticsCaseDeclarations("Ёж 2.9", new FakeApp(dir), "ru.žuk"))),
                new Libraries(() -> new StringReader("Application,\"Static Public Methods, %\",\"Static Private Methods, %\",\"Static Package-Private Methods, %\",\"Static Protected, %\"\nЁж 2.9,31.4,0,0,0\n")),
                new Libraries(
                    () -> new StringReader("Application,\"Static Methods, %\",\"Unresolved Calls, %\"\nЁж 2.9,14.6,2.3\n")
                )
            ).text(),
            Matchers.containsString("Ёж 2.9 & 27.3 & 9.1 & 45.5 & 18.2 & 14.6 & 31.4 & 2.3 \\\\")
        );
    }
}
