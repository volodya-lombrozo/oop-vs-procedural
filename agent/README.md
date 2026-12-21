# Agent

A Java agent that measures what the objects of a program cost at runtime.
The JVM loads it with `-javaagent:agent.jar=<mode>,<prefix>`, where the mode
is `sites`, `methods`, or `bytes` and the prefix is the absolute path that
starts the names of the files that the agent watches and writes.

In the mode `sites`, the agent rewrites, with [ASM](https://asm.ow2.io), every
class that the JVM loads outside the JDK.
It adds a counter to every call site and every `new` instruction, and passes
the receiver of every `invokevirtual` and `invokeinterface` call to a counter
of its site, which counts the calls by the class of the receiver.
For every receiver class of a site, it also keeps the identity hash codes of up
to 64 distinct receivers, so that it tells an object that the site reuses from
objects that are fresh at every call: it counts the distinct receivers, up to
64, and the calls whose receiver it has already seen at the site.
Once it holds 64 codes, a receiver that it has not seen counts neither as an
instance nor as a reuse, so 64 instances mean 64 or more, and the reuses then
count only the calls on the 64 receivers that it holds.
In the mode `methods`, it rewrites the same classes so that every method with
code counts every entry into it, whoever calls it.
In the mode `bytes`, it leaves the program as it is.

In every mode, the agent waits for the file `<prefix>.start`, forgets every
count it made before, waits for the file `<prefix>.stop`, and then writes three
files: `<prefix>.window.csv`, with the start and the end of the window and the
bytes that all threads allocated in between, `<prefix>.sites.csv`, with
the calls of every site in the window, by receiver class and by the class
that declares the method that each receiver class runs, with the distinct
receivers of that class and the calls that reused one of them, and
`<prefix>.methods.csv`, with the calls of every method in the window, by its
class, its name, and its descriptor.

The script [run.sh](../cost-of-oop/src/main/profiling/run.sh) creates both
marks, and the [Makefile](../Makefile) runs it for every program.
