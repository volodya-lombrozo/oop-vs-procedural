package profiling;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

final class JdkTest {

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsJavaHomeThatLinksToJdkOfPath(@TempDir final Path dir) throws Exception {
        final Path jdk = JdkTest.jdk(dir);
        MatcherAssert.assertThat(
            "The check failed, though JAVA_HOME is a link to the JDK of the java of the path",
            JdkTest.status(
                dir,
                jdk.resolve("bin"),
                Files.createSymbolicLink(dir.resolve("current"), jdk).toString(),
                ""
            ),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsJavaOfPathThatLinksIntoJavaHome(@TempDir final Path dir) throws Exception {
        final Path jdk = JdkTest.jdk(dir);
        final Path bin = Files.createDirectories(dir.resolve("shims"));
        Files.createSymbolicLink(bin.resolve("java"), jdk.resolve("bin/java"));
        MatcherAssert.assertThat(
            "The check failed, though the java of the path is a link into JAVA_HOME",
            JdkTest.status(dir, bin, jdk.toString(), ""),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void acceptsJavaOfPathThatIsLauncherOfJavaHome(@TempDir final Path dir) throws Exception {
        final Path jdk = JdkTest.jdk(dir);
        final Path launcher = dir.resolve("launchers/java");
        Files.createDirectories(launcher.getParent());
        Files.write(
            launcher,
            String.format("#!/usr/bin/env bash\nexec '%s/bin/java' \"$@\"\n", jdk).getBytes(StandardCharsets.UTF_8)
        );
        Files.setPosixFilePermissions(launcher, PosixFilePermissions.fromString("rwxr-xr-x"));
        MatcherAssert.assertThat(
            "The check failed, though the java of the path is a launcher that starts the JDK of JAVA_HOME",
            JdkTest.status(dir, launcher.getParent(), jdk.toString(), ""),
            Matchers.equalTo(0)
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void refusesJavaHomeOfAnotherBuildOfSameRelease(@TempDir final Path dir) throws Exception {
        final int release = new Random().nextInt(30);
        MatcherAssert.assertThat(
            "The check did not fail, though JAVA_HOME holds another build of the Java release of the path",
            JdkTest.status(
                dir,
                JdkTest.jdk(dir, release).resolve("bin"),
                JdkTest.jdk(dir, release).toString(),
                ""
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void refusesJavaHomeThatIsNotSet(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The check did not fail, though JAVA_HOME is not set",
            JdkTest.status(dir, JdkTest.jdk(dir).resolve("bin"), "", ""),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void refusesJavaHomeWithoutJava(@TempDir final Path dir) throws Exception {
        MatcherAssert.assertThat(
            "The check did not fail, though JAVA_HOME holds no bin/java",
            JdkTest.status(
                dir,
                JdkTest.jdk(dir).resolve("bin"),
                Files.createDirectories(dir.resolve("empty")).toString(),
                ""
            ),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void refusesJreHomeEvenOfJdkOfPath(@TempDir final Path dir) throws Exception {
        final Path jdk = JdkTest.jdk(dir);
        MatcherAssert.assertThat(
            "The check did not fail, though JRE_HOME is set",
            JdkTest.status(dir, jdk.resolve("bin"), jdk.toString(), jdk.toString()),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void refusesJavaOfPathThatCompilesWithGraal(@TempDir final Path dir) throws Exception {
        final Path jdk = JdkTest.jdk(dir);
        Files.write(
            jdk.resolve("bin/java"),
            "echo '     bool UseJVMCICompiler      = true      {JVMCI product} {default}'\n"
                .getBytes(StandardCharsets.UTF_8),
            StandardOpenOption.APPEND
        );
        MatcherAssert.assertThat(
            "The check did not fail, though the java of the path compiles with Graal",
            JdkTest.status(dir, jdk.resolve("bin"), jdk.toString(), ""),
            Matchers.not(Matchers.equalTo(0))
        );
    }

    private static Path jdk(final Path dir) throws Exception {
        return JdkTest.jdk(dir, new Random().nextInt(30));
    }

    private static Path jdk(final Path dir, final int release) throws Exception {
        final Path java = dir.resolve(String.format("jdk-%d/bin/java", new Random().nextInt(1_000_000)));
        Files.createDirectories(java.getParent());
        Files.write(
            java,
            String.join(
                "\n",
                "#!/usr/bin/env bash",
                "echo 'Property settings:' >&2",
                "echo \"    java.home = $(cd -P \"$(dirname \"$(realpath \"$0\")\")/..\" && pwd -P)\" >&2",
                String.format("echo '    java.version = %d.0.2' >&2", release),
                ""
            ).getBytes(StandardCharsets.UTF_8)
        );
        Files.setPosixFilePermissions(java, PosixFilePermissions.fromString("rwxr-xr-x"));
        return java.getParent().getParent();
    }

    private static int status(final Path dir, final Path bin, final String home, final String jre)
        throws Exception {
        final ProcessBuilder builder = new ProcessBuilder(
            Paths.get("src/main/profiling/jdk.sh").toAbsolutePath().toString()
        ).redirectErrorStream(true).redirectOutput(dir.resolve("jdk.log").toFile());
        builder.environment().put(
            "PATH",
            String.join(File.pathSeparator, bin.toString(), builder.environment().get("PATH"))
        );
        builder.environment().remove("JAVA_HOME");
        builder.environment().remove("JRE_HOME");
        if (!home.isEmpty()) {
            builder.environment().put("JAVA_HOME", home);
        }
        if (!jre.isEmpty()) {
            builder.environment().put("JRE_HOME", jre);
        }
        final Process process = builder.start();
        if (!process.waitFor(90L, TimeUnit.SECONDS)) {
            process.destroy();
            throw new IllegalStateException("The script jdk.sh did not stop in 90 seconds");
        }
        return process.exitValue();
    }
}
