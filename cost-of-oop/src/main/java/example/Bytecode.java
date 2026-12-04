package example;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Command line entry that writes the bytecode of compiled classes as a listing of the paper.
 */
public final class Bytecode {

    public static void main(final String... args) throws IOException {
        Files.write(
            Paths.get(args[1]),
            new Figure(
                new Javap(args[0], Arrays.copyOfRange(args, 2, args.length)).text()
            ).text().getBytes(StandardCharsets.UTF_8)
        );
    }
}
