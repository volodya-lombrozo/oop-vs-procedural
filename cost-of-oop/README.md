# Programs Under Load

The eight Java programs whose libraries the paper analyzes, with everything
that runs them: a `start.sh` in the folder of each program, which starts it
with the JVM flags in `FLAGS` on the port in `PORT`, and the
[Apache JMeter](https://jmeter.apache.org) plan that loads it:

- [derby](src/main/profiling/derby)
- [dropwizard](src/main/profiling/dropwizard)
- [kafka](src/main/profiling/kafka)
- [micronaut](src/main/profiling/micronaut)
- [spring-mvc](src/main/profiling/spring-mvc)
- [struts](src/main/profiling/struts)
- [tomcat](src/main/profiling/tomcat)
- [vertx](src/main/profiling/vertx)

The script [run.sh](src/main/profiling/run.sh) runs one program under the
JMeter plan of its folder and marks the window in which the
[agent](../agent/README.md) measures it.
The [Makefile](../Makefile) runs every program in this way in six modes, five
times in each: with the agent counting the entries into every method, with the
agent probing every call site, and with the agent measuring the allocated bytes
with escape analysis on and off, under C2 and under Graal, and keeps the
results in `runs/`, which Git ignores.

The module also holds three verification programs, which call only static
methods, only instance methods, or both, so that the pipeline can be checked on
code whose kinds are known.
The script [solo.sh](src/main/profiling/solo.sh) runs one of them alone, with
no load, and the [Makefile](../Makefile) runs each of them once under the agent.

All further aggregations are performed in
the [oop-statistics-filter](../oop-statistics-filter/README.md) submodule.

## Ancestor

This submodule was
originally [a standalone repository](https://github.com/volodya-lombrozo/cost-of-oop).
