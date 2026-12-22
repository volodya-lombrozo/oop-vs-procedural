# Why Not Static?

How Often Java Programmers Choose Objects over Static Methods, and What For

[![DOI](https://zenodo.org/badge/785611469.svg)](https://zenodo.org/doi/10.5281/zenodo.11060929)

A static method in Java needs no object, so a call to one allocates nothing,
  while an instance method needs an object on the heap.
Nothing in the language forces a program to create objects of its own,
  yet programmers create them.
This study asks how often programmers choose objects over static methods
  in their own code, and what the object does that a static method could not.
It picks open source Java frameworks by hand,
  runs a program built on each of them under a Java agent of our own,
  and observes the libraries that these programs use heavily,
  one per source repository.
It counts the static and the instance methods among the declarations
  in the sources of these libraries, among the calls written in these sources,
  and among the calls that the programs execute,
  and it counts the instance methods that never use their object,
  override no method, and are overridden by no class of the library,
  and the allocation sites whose object serves one call and is dropped.
To check the premise, the agent also counts the receiver classes
  and the target methods that every call site of these libraries sees,
  and the bytes that the programs allocate with escape analysis on and off,
  under two JIT compilers, C2 and Graal.

## Structure of the Repository

This mono-repository contains the following modules:

- [cost-of-oop](cost-of-oop/README.md) - the main module with the eight Java
  programs that the study runs, the scripts that start each of them, and their
  Apache JMeter plans.
- [agent](agent/README.md) - a Java agent that counts the entries into every
  method of a program outside the JDK, or counts, at every call site, the calls
  by the class of their receiver and the method that they reach, how many
  distinct receivers made them, and the objects that every site allocates, and
  measures the bytes that the program allocates in a window of time.
- [oop-statistics-filter](oop-statistics-filter/README.md) - the module that
  aggregates the runs of the programs into final CSV files that might be used
  for further analysis.

## How to Build

You need Java 21+, Maven, Git, `curl`, `wget`, `unzip`, GNU Make 4+, and a LaTeX
distribution with `latexmk` and `pgfplots`.
You also need [GraalVM Community Edition][graalvm] for the same Java release
as the `java` of your path, unpacked anywhere, since two modes of the runs
measure the programs under Graal, its JIT compiler; its license is GPLv2 with
the Classpath Exception, and we run GraalVM CE 24.0.2 next to OpenJDK 24.0.2.
Nothing has to be installed: `GRAALVM_HOME` tells Make where its home is, the
directory that holds `bin/java`, and no other mode and no other command runs
on it.
`JAVA_HOME` must hold the JDK of the `java` of your path, and `JRE_HOME` must
not be set, since the launchers of Kafka and Tomcat take their JVM from these
variables and not from the path. Then run:

```bash
make GRAALVM_HOME=/path/to/graalvm
```

[graalvm]: https://github.com/graalvm/graalvm-ce-builds/releases

This builds [cost-of-oop](cost-of-oop/README.md), runs its programs under the
[agent](agent/README.md), aggregates the runs with
[oop-statistics-filter](oop-statistics-filter/README.md) into
`libraries.csv` and `verification.csv`, counts the methods declared in the
sources of all libraries into `declarations.csv` and the calls written in them
into `call-sites.csv`, counts the instance methods that never load `this`
and their calls into `selfless.csv`, counts the allocation sites whose object
serves one call and is dropped, and their allocations, into `disposable.csv`,
draws the cases of RQ2 at random from the allocation sites that ran into
`cases.json`, measures the picked frameworks against
the criteria of the paper into `selection.csv`, all of them in `oop-statistics-filter/target/`,
generates the tables, the histogram, and the numbers of the paper as LaTeX
files in `paper/tmp/`, checks them against the premises in
`paper/premises.txt`, on which sentences of the paper rest, and compiles
`paper/main.pdf`.
The aggregation downloads the sources and the JARs of all analyzed libraries
into `~/.cache/oop-filter-cache`, which takes a few
minutes the first time. Git ignores all
these CSV and JSON files, since Make generates them from the runs and the
downloaded sources and JARs.

No build asks GitHub for the stars and forks of the frameworks. They come from
`oop-statistics-filter/selection-snapshot.csv`, which Git keeps together with
the day when they were fetched, so that the same commit always gives the same
table in the paper. Only this command refreshes that file from the GitHub API,
with the token in `GITHUB_TOKEN` if one is set, and the new numbers reach the
paper once the file is committed:

```bash
make snapshot
```

`make` runs each of the eight programs under its JMeter plan with the
[agent](agent/README.md) in six modes, five times in each: with the agent
counting the entries into every method, which give the calls of the libraries,
with the agent probing every call site and allocation, and with the agent only
measuring the bytes the program allocates, with escape analysis on and with it
off, under C2 on the `java` of the path (`plain` and `noescape`) and under
Graal on the JVM of `GRAALVM_HOME` (`graal` and `graal-noescape`).
Graal has one escape analysis, the partial one, and `graal-noescape` turns it
off with `-Djdk.graal.PartialEscapeAnalysis=false`.
Neither flag turns off escape analysis alone: `-XX:-DoEscapeAnalysis` of
`noescape` also turns off the aggressive elimination of boxing of C2
(`AggressiveUnboxing`), and the flag of Graal also turns off its early read
elimination.
Before anything else, Make stops when `GRAALVM_HOME` is not set, when its
GraalVM is of another Java release than the `java` of the path, when
`JAVA_HOME` does not hold the JDK that this `java` starts, when `JRE_HOME`
is set, or when this `java` compiles with Graal by default, so that no program
runs on a third JDK and the modes of C2 measure C2.
A run in these two modes fails as soon as its program has started unless the
log of the program says that Graal compiles it from its native library.
It also runs the three verification programs of
[cost-of-oop](cost-of-oop/README.md) once each, alone, with the agent counting
the entries into their methods.
It downloads JMeter, Jetty, and the published binaries of Derby, Kafka, Tomcat,
and the Showcase of Struts into `~/.cache/oop-experiment`, builds the other
programs there from their sources, writes every run into `runs/`, and
aggregates the runs into `dispatch.csv` and
`allocations.csv` in `oop-statistics-filter/target/`.
Each run asks `python3` for ports that no other program holds, so the runs
never clash with a local service or with each other.
By default, each run warms up for 5 seconds after JMeter has gone once
through its plan, and measures for 5 seconds,
and each program runs 5 times in each mode,
which is enough to check the pipeline, and Git ignores all its files.
The numbers of the final copy of the paper come from longer runs, which take
about twenty-five hours, since each program serves its load for five minutes
before we measure it: in a trial with Spring, C2 had not compiled the request
path after 30 seconds of load, and we give Graal the same time without having
tried it.
A change of `WARMUP`, `WINDOW`, or `REPEATS` starts these runs again, and so
does a plain `make` after them, which measures again with the short defaults:

```bash
make ultimate GRAALVM_HOME=/path/to/graalvm
```

## Citation

If you use this software in your research, please cite it using the following
[entry](CITATION.cff).
