package filter.runs;

import filter.csv.Sheet;
import filter.tex.Libraries;
import filter.tex.TexDispatchRows;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class DispatchTest {

    @Test
    void sharesDispatchedCallsAtSitesWithOneReceiver(@TempDir final Path dir) throws IOException {
        DispatchTest.write(
            dir,
            "0,virtual,a.Ü,m()V,a.Ü,n,()V,a.Ü,a.Ü,30",
            "1,interface,a.Ü,m()V,a.I,k,()V,a.X,a.X,10",
            "1,interface,a.Ü,m()V,a.I,k,()V,a.Y,a.Y,10",
            "1,interface,a.Ü,m()V,a.I,k,()V,a.Z,a.Z,10"
        );
        MatcherAssert.assertThat(
            "does not share the dispatched calls made at sites that saw one receiver class",
            new Cell(new Dispatch("A 1", new Run(dir, "probed"), "a").cells(), "One Receiver, %").value(),
            Matchers.equalTo("50.0000")
        );
    }

    @Test
    void sharesDispatchedCallsAtSitesWithOneTarget(@TempDir final Path dir) throws IOException {
        DispatchTest.write(
            dir,
            "4,virtual,b.C,m()V,b.Animal,s,()V,b.Cat,b.Animal,6",
            "4,virtual,b.C,m()V,b.Animal,s,()V,b.Dog,b.Animal,6",
            "4,virtual,b.C,m()V,b.Animal,s,()V,b.Cow,b.Animal,6",
            "7,virtual,b.C,m()V,b.Shape,a,()V,b.Square,b.Square,1",
            "7,virtual,b.C,m()V,b.Shape,a,()V,b.Circle,b.Circle,1"
        );
        MatcherAssert.assertThat(
            "does not share the dispatched calls made at sites whose receivers reach one method",
            new Cell(new Dispatch("B 2", new Run(dir, "probed"), "b").cells(), "One Target, %").value(),
            Matchers.equalTo("90.0000")
        );
    }

    @Test
    void sharesMegamorphicCallsAmongAllCalls(@TempDir final Path dir) throws IOException {
        DispatchTest.write(
            dir,
            "0,static,c.D,m()V,c.E,f,()V,,,45",
            "1,special,c.D,m()V,c.F,<init>,()V,,,30",
            "2,interface,c.D,m()V,c.I,k,()V,c.X,c.X,10",
            "2,interface,c.D,m()V,c.I,k,()V,c.Y,c.Y,10",
            "2,interface,c.D,m()V,c.I,k,()V,c.Z,c.Y,5",
            "3,new,c.D,m()V,c.F,,,,,30"
        );
        MatcherAssert.assertThat(
            "does not share the calls at sites with more than two receivers and more than one target",
            new Cell(new Dispatch("C 3", new Run(dir, "probed"), "c").cells(), "Megamorphic Calls, %").value(),
            Matchers.equalTo("25.0000")
        );
    }

    @Test
    void skipsCallsOfOtherPackages(@TempDir final Path dir) throws IOException {
        DispatchTest.write(
            dir,
            "0,static,d.G,m()V,d.H,f,()V,,,3",
            "1,static,dx.G,m()V,d.H,f,()V,,,8",
            "2,static,e.G,m()V,d.H,f,()V,,,9"
        );
        MatcherAssert.assertThat(
            "does not skip the calls made outside the packages of the library",
            new Cell(new Dispatch("D 4", new Run(dir, "probed"), "d").cells(), "Calls").value(),
            Matchers.equalTo(3L)
        );
    }

    @Test
    void skipsCallsThatProxyInPackageOfLibraryMakes(@TempDir final Path dir) throws IOException {
        DispatchTest.write(
            dir,
            "0,static,ĥ.G,m()V,ĥ.H,f,()V,,,7",
            "1,interface,ĥ.$Proxy41,hashCode()I,java.lang.reflect.InvocationHandler,invoke,()V,ĥ.H,ĥ.H,19",
            "2,virtual,ĥ.$Proxy41,hashCode()I,java.lang.Integer,intValue,()I,java.lang.Integer,java.lang.Integer,23"
        );
        MatcherAssert.assertThat(
            "does not skip the calls that a proxy in a package of the library makes",
            new Cell(new Dispatch("Ĥ 9", new Run(dir, "probed"), "ĥ").cells(), "Calls").value(),
            Matchers.equalTo(7L)
        );
    }

    @Test
    void keepsCallsThatLibraryMakesOnProxy(@TempDir final Path dir) throws IOException {
        DispatchTest.write(
            dir,
            "0,static,ĵ.G,m()V,ĵ.H,f,()V,,,5",
            "1,interface,ĵ.G,m()V,ĵ.I,k,()V,ĵ.$Proxy6,ĵ.$Proxy6,11"
        );
        MatcherAssert.assertThat(
            "does not keep the calls that a class of the library makes on a proxy",
            new Cell(new Dispatch("Ĵ 2", new Run(dir, "probed"), "ĵ").cells(), "Calls").value(),
            Matchers.equalTo(16L)
        );
    }

    @Test
    void dividesAllocationsByRequests(@TempDir final Path dir) throws IOException {
        DispatchTest.write(
            dir,
            "0,static,f.G,m()V,f.H,f,()V,,,3",
            "1,new,f.G,m()V,f.H,,,,,100"
        );
        MatcherAssert.assertThat(
            "does not divide the allocations of the library by the requests that the program served",
            new Cell(new Dispatch("F 5", new Run(dir, "probed"), "f").cells(), "Allocations per Request").value(),
            Matchers.equalTo(25L)
        );
    }

    @Test
    void rejectsLibraryWithoutCalls(@TempDir final Path dir) throws IOException {
        DispatchTest.write(dir, "0,static,g.G,m()V,g.H,f,()V,,,3");
        final Dispatch dispatch = new Dispatch("H 6", new Run(dir, "probed"), "h");
        Assertions.assertThrows(
            IllegalStateException.class,
            dispatch::cells,
            "does not reject a library that made no calls in the window"
        );
    }

    @Test
    void namesColumnsThatTableOfDispatchFinds(@TempDir final Path dir) throws IOException {
        DispatchTest.write(
            dir,
            "0,static,nj.A,m()V,nj.B,f,()V,,,41",
            "1,special,nj.A,m()V,nj.B,<init>,()V,,,23",
            "2,virtual,nj.A,m()V,nj.B,g,()V,nj.B,nj.B,17",
            "3,interface,nj.A,m()V,nj.I,k,()V,nj.X,nj.I,5",
            "3,interface,nj.A,m()V,nj.I,k,()V,nj.Y,nj.I,4",
            "4,interface,nj.A,m()V,nj.J,h,()V,nj.X,nj.X,6",
            "4,interface,nj.A,m()V,nj.J,h,()V,nj.Y,nj.Y,3",
            "4,interface,nj.A,m()V,nj.J,h,()V,nj.Z,nj.Y,1",
            "5,new,nj.A,m()V,nj.B,,,,,50"
        );
        MatcherAssert.assertThat(
            "does not name its columns as the table of dispatch asks for them",
            new TexDispatchRows(
                new Libraries(new Sheet(new Dispatch("Ŋ 3.7", new Run(dir, "probed"), "nj")))
            ).text(),
            Matchers.containsString("Ŋ 3.7 & 41.0 & 23.0 & 36.0 & 47.2 & 25.0 & 27.8 & 72.2 & 10.0 & 13 \\\\")
        );
    }

    private static void write(final Path dir, final String... rows) throws IOException {
        Files.write(
            dir.resolve("probed.sites.csv"),
            String.format(
                "site,kind,caller,method,owner,name,descriptor,receiver,target,calls\n%s\n",
                String.join("\n", rows)
            ).getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("probed.window.csv"),
            "start,stop,bytes\n100,200,3\n".getBytes(StandardCharsets.UTF_8)
        );
        Files.write(
            dir.resolve("probed.jtl"),
            "timeStamp,success\n100,true\n120,true\n150,true\n200,true\n".getBytes(StandardCharsets.UTF_8)
        );
    }
}
