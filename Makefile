.ONESHELL:
.SHELLFLAGS := -e -o pipefail -c
SHELL := bash
.DELETE_ON_ERROR:
.DEFAULT_GOAL := all

PROFILING := cost-of-oop/src/main/profiling
FILTER := oop-statistics-filter
CLASSPATH := $(FILTER)/target/classpath.txt
LIBRARIES := $(FILTER)/libraries.csv
VERIFICATION := $(FILTER)/verification.csv
DECLARATIONS := $(FILTER)/declarations.csv
SITES := $(FILTER)/call-sites.csv
SELECTION := $(FILTER)/selection.csv
DROPPED := $(FILTER)/dropped.csv
EXAMPLE := cost-of-oop/target/classpath.txt
TIMINGS := cost-of-oop/target/example.properties
TEX := $(addprefix paper/,$(sort $(shell grep -oE 'tex/[a-z0-9.-]+\.tex' paper/main.tex)))

.PHONY: all profiling profile aggregation paper clean

all: profiling aggregation paper

profiling: cost-of-oop/target/verification-half.jar

cost-of-oop/target/verification-half.jar: cost-of-oop/pom.xml $(shell find cost-of-oop/src/main/java cost-of-oop/src/test -name '*.java')
	mvn -f cost-of-oop/pom.xml -B -Pverification package

$(EXAMPLE): cost-of-oop/pom.xml $(shell find cost-of-oop/src/main/java cost-of-oop/src/test -name '*.java')
	mvn -f cost-of-oop/pom.xml -B test dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
	touch $@

$(TIMINGS): $(EXAMPLE)
	java -cp "cost-of-oop/target/classes:$$(cat $(EXAMPLE))" example.Measure $@

profile:
	test -n "$${PROFILER}" || { echo "PROFILER must point to the YourKit Resources directory to profile" >&2; exit 1; }
	test -n "$${JMETER_PATH}" || { echo "JMETER_PATH must point to the JMeter bin directory to profile" >&2; exit 1; }
	for script in $(PROFILING)/*/*-profiling.sh; do
	  (cd "$$(dirname "$${script}")" && "./$$(basename "$${script}")")
	done

aggregation: $(LIBRARIES) $(VERIFICATION) $(DECLARATIONS) $(SITES) $(SELECTION) $(DROPPED)

$(CLASSPATH): $(FILTER)/pom.xml $(shell find $(FILTER)/src -name '*.java')
	mvn -f $(FILTER)/pom.xml -B test dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
	touch $@

$(LIBRARIES): $(wildcard $(PROFILING)/*/method-list-cpu.csv) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterLibraries $(PROFILING) $@

$(DROPPED): $(PROFILING)/dropwizard/method-list-cpu.csv $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterDropped $(PROFILING) $@

$(SELECTION): $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterSelection $@

$(VERIFICATION): $(wildcard $(PROFILING)/verification-*/method-list-cpu.csv) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterVerificationApplications $(PROFILING) $@

$(DECLARATIONS): $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterDeclarations $@

$(SITES): $(CLASSPATH)
	java -Xss16m -Xmx8g -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterCallSites $@

paper: paper/main.pdf

paper/tex/declared-%.tex: $(DECLARATIONS) $(LIBRARIES) $(SITES) $(CLASSPATH)
	mkdir -p paper/tex
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperDeclarations declared-$* $(DECLARATIONS) $(LIBRARIES) $(SITES) $@

paper/tex/sites-%.tex: $(DECLARATIONS) $(LIBRARIES) $(SITES) $(CLASSPATH)
	mkdir -p paper/tex
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperDeclarations sites-$* $(DECLARATIONS) $(LIBRARIES) $(SITES) $@

paper/tex/workload-%.tex: $(wildcard $(PROFILING)/*/*.jmx) $(wildcard $(PROFILING)/*/method-list-cpu.csv) $(CLASSPATH)
	mkdir -p paper/tex
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperWorkloads $* $(PROFILING) $@

paper/tex/selection-%.tex: $(SELECTION) $(CLASSPATH)
	mkdir -p paper/tex
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperSelection $* $(SELECTION) $@

paper/tex/excluded-%.tex: $(wildcard $(PROFILING)/*/method-list-cpu.csv) $(CLASSPATH)
	mkdir -p paper/tex
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperExclusions $* $(PROFILING) $@

paper/tex/dropped-%.tex: $(DROPPED) $(CLASSPATH)
	mkdir -p paper/tex
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.Paper $* $(DROPPED) $@

paper/tex/programs.tex: $(CLASSPATH)
	mkdir -p paper/tex
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperPrograms $@

paper/tex/bytecode-procedural.tex: $(EXAMPLE)
	mkdir -p paper/tex
	java -cp "cost-of-oop/target/classes:$$(cat $(EXAMPLE))" example.Bytecode cost-of-oop/target/classes $@ example.Procedural

paper/tex/bytecode-object-oriented.tex: $(EXAMPLE)
	mkdir -p paper/tex
	java -cp "cost-of-oop/target/classes:$$(cat $(EXAMPLE))" example.Bytecode cost-of-oop/target/classes $@ example.ObjectOriented 'example.ObjectOriented$$Foo' 'example.ObjectOriented$$Bar'

paper/tex/example-%.tex: $(TIMINGS) $(EXAMPLE)
	mkdir -p paper/tex
	java -cp "cost-of-oop/target/classes:$$(cat $(EXAMPLE))" example.Paper $* $< $@

paper/tex/%.tex: $(LIBRARIES) $(CLASSPATH)
	mkdir -p paper/tex
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.Paper $* $< $@

paper/main.pdf: paper/main.tex paper/main.bib paper/lipics-v2021.cls $(TEX)
	latexmk -cd -pdf -interaction=nonstopmode -halt-on-error paper/main.tex

clean:
	latexmk -cd -C paper/main.tex
	rm -rf paper/tex paper/main.vtc $(LIBRARIES) $(VERIFICATION) $(DECLARATIONS) $(SITES) $(SELECTION) $(DROPPED)
	mvn -f cost-of-oop/pom.xml -B -q clean
	mvn -f $(FILTER)/pom.xml -B -q clean
