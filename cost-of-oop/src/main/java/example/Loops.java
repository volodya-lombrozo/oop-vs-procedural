package example;

import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;

/**
 * JMH benchmark of the two loops of the motivating example, which returns each sum so that
 * the compiler cannot drop the loop that computes it.
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
public class Loops {

    @Benchmark
    public int procedural() {
        return Procedural.sum();
    }

    @Benchmark
    public int objectOriented() {
        return ObjectOriented.sum();
    }
}
