package example;

/**
 * The procedural program of the motivating example, which halves every number of a long
 * loop with static methods alone and instantiates no objects, printed in the paper as is.
 */
public class Procedural {
  static int foo(int u) { return u; }
  static int bar(int u) { return u / 2; }
  static int sum() {
    int sum = 0;
    for (int i = 0; i < 40_000_000; ++i)
      { sum += bar(foo(i)); }
    return sum; } }
