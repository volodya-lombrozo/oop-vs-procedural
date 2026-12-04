package example;

/**
 * The object-oriented program of the motivating example, which computes what the procedural
 * one computes, but wraps every number into two objects that decorate each other, printed
 * in the paper as is.
 */
class ObjectOriented {
  interface Type { int total(); }
  static class Foo implements Type {
    private int i; Foo(int i) { this.i = i; }
    @Override public int total() { return i; } }
  static class Bar implements Type {
    private Type t; Bar(Type t) { this.t = t; }
    @Override public int total()
      { return t.total() / 2; } }
  static int sum() {
    int sum = 0;
    for (int i = 0; i < 40_000_000; ++i)
      { sum += new Bar(new Foo(i)).total(); }
    return sum; } }
