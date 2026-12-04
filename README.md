# Object-Oriented vs. Procedural: A Profiling Insight into Java Method Usage Patterns

[![DOI](https://zenodo.org/badge/785611469.svg)](https://zenodo.org/doi/10.5281/zenodo.11060929)

In contemporary software development, the extent to which Java applications
utilize object-oriented programming paradigms remains a subject of interest.
Given that some studies highlight the significant overhead of OOP, it is crucial
to examine how modern applications address this issue and determine if they tend
to shift towards procedural approach for enhanced performance. This study
counts the methods declared in the sources of 28 open source Java frameworks
and evaluates their runtime behavior with the help of
[YourKit](https://www.yourkit.com) profiler. Developers declared far fewer
static methods than instance methods and constructors in every framework,
which shows their choice of the object-oriented approach. The few static
methods they wrote, however, take a larger share of executed calls than of
declarations in most frameworks.

## Structure of the Repository

This mono-repository contains the following modules:

- [cost-of-oop](cost-of-oop/README.md) - the main module with the profiling
  results of 28 Java frameworks. This module contains all scripts used for
  profiling each program. This includes the program startup procedures, the
  initialization of the profiler, result exports, and testing scripts such as
  those for Apache JMeter projects.
- [oop-statistics-filter](oop-statistics-filter/README.md) - the module that
  holds the code that aggregates the profiling results received in the
  [cost-of-oop](cost-of-oop/README.md) module. This module creates final CSV
  files that might be used for further analysis.

## How to Build

You need Java 11+, Maven, Git, `wget`, `unzip`, GNU Make 4+, and a LaTeX
distribution with `latexmk` and `pgfplots`. Then run:

```bash
export GITHUB_TOKEN=...
make
```

This builds [cost-of-oop](cost-of-oop/README.md), aggregates its
profiling results with
[oop-statistics-filter](oop-statistics-filter/README.md) into
`libraries-new.csv` and `verification.csv`, counts the methods declared in the
sources of all frameworks into `declarations.csv` and the calls written in them
into `call-sites.csv`, generates the tables, the
histogram, and the numbers of the paper as LaTeX files in `paper/tex/`, and
compiles `paper/main.pdf`. The aggregation downloads the sources of all
analyzed frameworks into `~/.cache/oop-filter-cache` and reads their
statistics from the GitHub API, which is why it needs the token.

To build only the paper from the committed `libraries-new.csv` and
`declarations.csv`, without a token, tell Make to consider both files up to
date:

```bash
make -o oop-statistics-filter/libraries-new.csv \
  -o oop-statistics-filter/declarations.csv paper
```

Git ignores `call-sites.csv`, so Make still generates it, which downloads the
sources of all frameworks into `~/.cache/oop-filter-cache` and takes a few
minutes.

Profiling itself is not part of `make`, since it needs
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
