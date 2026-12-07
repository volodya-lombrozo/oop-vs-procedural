# Object-Oriented vs. Procedural: A Profiling Insight into Java Method Usage Patterns

[![DOI](https://zenodo.org/badge/785611469.svg)](https://zenodo.org/doi/10.5281/zenodo.11060929)

In contemporary software development, the extent to which Java applications
utilize object-oriented programming paradigms remains a subject of interest.
Given that some studies highlight the significant overhead of OOP, it is crucial
to examine how modern applications address this issue and determine if they tend
to shift towards procedural approach for enhanced performance. This study
picks nine open source Java frameworks by hand, profiles nine programs built on
them with the help of [YourKit](https://www.yourkit.com) profiler, leaves out
the profile of H2, and observes every library above 20,000 calls in the other
eight profiles, one per source repository. It counts the methods
declared in the sources of these libraries and the calls to them. Developers
declared far fewer static methods than instance methods and constructors in
every library, which shows their choice of the object-oriented approach. The
few static methods they wrote, however, take a larger share of executed calls
than of declarations in most libraries.

## Structure of the Repository

This mono-repository contains the following modules:

- [cost-of-oop](cost-of-oop/README.md) - the main module with the profiling
  results of nine Java programs. This module contains all scripts used for
  profiling each program. This includes the program startup procedures, the
  initialization of the profiler, result exports, and testing scripts such as
  those for Apache JMeter projects.
- [agent](agent/README.md) - a Java agent that counts, at every call site of a
  program outside the JDK, the calls by the class of their receiver and the
  method that they reach, counts the objects that every site allocates, and
  measures the bytes that the program allocates in a window of time.
- [oop-statistics-filter](oop-statistics-filter/README.md) - the module that
  holds the code that aggregates the profiling results received in the
  [cost-of-oop](cost-of-oop/README.md) module. This module creates final CSV
  files that might be used for further analysis.

## How to Build

You need Java 21+, Maven, Git, `curl`, `wget`, `unzip`, GNU Make 4+, and a LaTeX
distribution with `latexmk` and `pgfplots`. Then run:

```bash
make
```

This builds [cost-of-oop](cost-of-oop/README.md), aggregates its
profiling results with
[oop-statistics-filter](oop-statistics-filter/README.md) into
`libraries.csv` and `verification.csv`, counts the methods declared in the
sources of all libraries into `declarations.csv` and the calls written in them
into `call-sites.csv`, measures the picked frameworks against the criteria of
the paper into `selection.csv`, all of them in `oop-statistics-filter/target/`,
generates the tables, the histogram, and the numbers of the paper as LaTeX
files in `paper/tmp/`, and compiles `paper/main.pdf`.
The aggregation downloads the sources and the JARs of all analyzed libraries
into `~/.cache/oop-filter-cache`, which takes a few
minutes the first time, and reads the stars and forks of the frameworks from
the GitHub API, with the token in `GITHUB_TOKEN` if one is set. Git ignores all
these CSV files, since Make generates them from the committed profiles, the
downloaded sources and JARs, and GitHub.

`make` also runs the eight programs again, each three times under its JMeter
plan, with the [agent](agent/README.md) instead of YourKit: once with the agent
probing every call site and allocation, and twice with the agent only measuring
the bytes the program allocates, with escape analysis on and off.
It downloads JMeter, Derby, Kafka, Tomcat, Jetty, and the Spring guide into
`~/.cache/oop-experiment`, builds the other programs in place, writes every run
into `runs/`, and aggregates the runs into `dispatch.csv` and
`allocations.csv` in `oop-statistics-filter/target/`.
Each run asks `python3` for ports that no other program holds, so the runs
never clash with a local service or with each other.
By default, each run warms up for 5 seconds and measures for 5 seconds,
which is enough to check the pipeline, and Git ignores all its files.
The numbers of the final copy of the paper come from longer runs, which take
about three hours, since each program serves its load for five minutes before
we measure it, so that the JIT compiler has compiled its request path with C2.
A change of `WARMUP` or `WINDOW` starts these runs again, and so does a plain
`make` after them, which measures again with the short defaults:

```bash
make ultimate
```

Profiling with YourKit itself is not part of `make`, since it needs
[YourKit](https://www.yourkit.com) and
[JMeter](https://jmeter.apache.org) installed locally, as explained in
[cost-of-oop](cost-of-oop/src/main/profiling/README.md). Each script also
expects its example program to be built or downloaded by hand, and some
scripts still hold paths of the original author's machine, so read and adjust
them first. Then `make profile` runs all of them and overwrites the
`method-list-cpu.csv` files:

```bash
PROFILER=/path/to/YourKit/Resources JMETER_PATH=/path/to/jmeter/bin make profile
```

## Citation

If you use this software in your research, please cite it using the following
[entry](CITATION.cff).
