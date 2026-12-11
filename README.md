# Object-Oriented vs. Procedural: A Profiling Insight into Java Method Usage Patterns

[![DOI](https://zenodo.org/badge/785611469.svg)](https://zenodo.org/doi/10.5281/zenodo.11060929)

In contemporary software development, the extent to which Java applications
utilize object-oriented programming paradigms remains a subject of interest.
Given that some studies highlight the significant overhead of OOP, it is crucial
to examine how modern applications address this issue and determine if they tend
to shift towards procedural approach for enhanced performance. This study
picks eight open source Java frameworks by hand, runs a program built on each of
them five times under a Java agent of our own that counts every entry into
every method outside the JDK, and observes every library above 20 calls per
request in these profiles that enters at least 50 of its methods in a run, one
per source repository. It counts the methods
declared in the sources of these libraries and the calls to them. Developers
declared fewer static methods than instance methods and constructors combined
in every library, which shows their choice of the object-oriented approach. The
few static methods they wrote, however, take a larger share of executed calls
than of declarations in most libraries.

## Structure of the Repository

This mono-repository contains the following modules:

- [cost-of-oop](cost-of-oop/README.md) - the main module with the eight Java
  programs that the study runs, the scripts that start each of them, and their
  Apache JMeter plans.
- [agent](agent/README.md) - a Java agent that counts the entries into every
  method of a program outside the JDK, or counts, at every call site, the calls
  by the class of their receiver and the method that they reach, and the objects
  that every site allocates, and measures the bytes that the program allocates
  in a window of time.
- [oop-statistics-filter](oop-statistics-filter/README.md) - the module that
  aggregates the runs of the programs into final CSV files that might be used
  for further analysis.

## How to Build

You need Java 21+, Maven, Git, `curl`, `wget`, `unzip`, GNU Make 4+, and a LaTeX
distribution with `latexmk` and `pgfplots`. Then run:

```bash
make
```

This builds [cost-of-oop](cost-of-oop/README.md), runs its programs under the
[agent](agent/README.md), aggregates the runs with
[oop-statistics-filter](oop-statistics-filter/README.md) into
`libraries.csv` and `verification.csv`, counts the methods declared in the
sources of all libraries into `declarations.csv` and the calls written in them
into `call-sites.csv`, measures the picked frameworks against the criteria of
the paper into `selection.csv`, all of them in `oop-statistics-filter/target/`,
generates the tables, the histogram, and the numbers of the paper as LaTeX
files in `paper/tmp/`, checks them against the premises in
`paper/premises.txt`, on which sentences of the paper rest, and compiles
`paper/main.pdf`.
The aggregation downloads the sources and the JARs of all analyzed libraries
into `~/.cache/oop-filter-cache`, which takes a few
minutes the first time. Git ignores all
these CSV files, since Make generates them from the runs and the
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
[agent](agent/README.md) in four modes, five times in each: with the agent
counting the entries into every method, which give the calls of the libraries,
with the agent probing every call site and allocation, and with the agent only
measuring the bytes the program allocates, with escape analysis on and with it
off.
It also runs the three verification programs of
[cost-of-oop](cost-of-oop/README.md) once each, alone, with the agent counting
the entries into their methods.
It downloads JMeter, Derby, Kafka, Tomcat, Jetty, and Spring PetClinic into
`~/.cache/oop-experiment`, builds the other programs in place, writes every run
into `runs/`, and aggregates the runs into `dispatch.csv` and
`allocations.csv` in `oop-statistics-filter/target/`.
Each run asks `python3` for ports that no other program holds, so the runs
never clash with a local service or with each other.
By default, each run warms up for 5 seconds after JMeter has gone once
through its plan, and measures for 5 seconds,
and each program runs 5 times in each mode,
which is enough to check the pipeline, and Git ignores all its files.
The numbers of the final copy of the paper come from longer runs, which take
about seventeen hours, since each program serves its load for five minutes
before we measure it, so that the JIT compiler has compiled its request path
with C2.
A change of `WARMUP`, `WINDOW`, or `REPEATS` starts these runs again, and so
does a plain `make` after them, which measures again with the short defaults:

```bash
make ultimate
```

## Citation

If you use this software in your research, please cite it using the following
[entry](CITATION.cff).
