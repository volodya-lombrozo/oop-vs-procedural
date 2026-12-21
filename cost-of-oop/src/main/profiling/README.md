# How to Run the Programs

Each folder here holds one program: a `start.sh` that starts it with the JVM
flags in `FLAGS` on the port in `PORT`, and the JMeter plan that loads it.
The script [run.sh](run.sh) runs one program under its plan and marks the
window in which the [agent](../../../../agent/README.md) measures it, while
[solo.sh](solo.sh) runs a verification program alone, with no load.
Both scripts source [window.sh](window.sh) to wait for the agent, and it fails
a run whose window, as the agent wrote it, is more than a second longer or
shorter than `WINDOW`; the window is longer when the machine is suspended in
the middle of it.
The script `run.sh` also fails a run when JMeter recorded a failed request
inside the window, when it recorded no request there, and when it is not alive
at the start or at the end of the window, so that Make stops at that run and
not after the last one.
Since JMeter records a request only when it ends, `run.sh` judges the window
only after every thread of the plan has ended the request it was making when
the window closed, and fails the run when one of them has not ended it 30
seconds later.
When `GRAALVM` holds the home of a GraalVM, `run.sh` starts the program, and
only the program, on the JVM of that home, and fails the run as soon as the
port is open unless the log of the program says that Graal compiles it from
its native library.
The script [jdk.sh](jdk.sh) fails unless `JAVA_HOME` holds the JDK that the
`java` of the path starts and `JRE_HOME` is not set, since the launchers of
Kafka and Tomcat take their JVM from these variables, while the other start
scripts call the `java` of the path; it also fails when that `java` compiles
with Graal by default, as a GraalVM does, since the modes of C2 would then
measure Graal; Make runs it before the runs.

The [Makefile](../../../../Makefile) downloads or builds every program and runs
it.
To run one program once, with the agent counting the entries into its methods,
ask Make for the file of that run, for example:

```shell
make runs/micronaut/traced-1.window.csv
```

The run leaves its files under `runs/micronaut/traced-1.*`: the window, the
JMeter samples, the log of the program, and `traced-1.methods.csv`, which lists
every method that the program entered in the window, by its class, its name,
and its descriptor, with the number of its calls.
