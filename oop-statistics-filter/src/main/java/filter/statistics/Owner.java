package filter.statistics;

/**
 * The class that declares a method, as the binary name before the last dot ahead of the
 * descriptor in the text with which the agent and the bytecode name the method, such as
 * {@code org.x.Foo$Bar} in {@code org.x.Foo$Bar.run(Ljava/lang/String;)V}.
 */
final class Owner {

    private final String method;

    Owner(final String method) {
        this.method = method;
    }

    String name() {
        return this.method.substring(0, this.method.lastIndexOf('.', this.method.indexOf('(')));
    }
}
