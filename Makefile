.ONESHELL:
.SHELLFLAGS := -e -o pipefail -c
SHELL := bash
.DELETE_ON_ERROR:
.DEFAULT_GOAL := all

PROFILING := cost-of-oop/src/main/profiling
FILTER := oop-statistics-filter
CLASSPATH := $(FILTER)/target/classpath.txt
LIBRARIES := $(FILTER)/target/libraries.csv
VERIFICATION := $(FILTER)/target/verification.csv
DECLARATIONS := $(FILTER)/target/declarations.csv
SITES := $(FILTER)/target/call-sites.csv
SELECTION := $(FILTER)/target/selection.csv
EXAMPLE := cost-of-oop/target/classpath.txt
TIMINGS := cost-of-oop/target/example.properties
TEX := $(addprefix paper/,$(sort $(shell grep -ohE 'tmp/[a-z0-9.-]+\.(tex|java)' paper/main.tex paper/tex/*.tex)))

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

aggregation: $(LIBRARIES) $(VERIFICATION) $(DECLARATIONS) $(SITES) $(SELECTION)

$(CLASSPATH): $(FILTER)/pom.xml $(shell find $(FILTER)/src -name '*.java')
	mvn -f $(FILTER)/pom.xml -B test dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
	touch $@

$(LIBRARIES): $(wildcard $(PROFILING)/*/method-list-cpu.csv) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterLibraries $(PROFILING) $@

$(SELECTION): $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterSelection $@

$(VERIFICATION): $(wildcard $(PROFILING)/verification-*/method-list-cpu.csv) cost-of-oop/target/verification-half.jar $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterVerificationApplications $(PROFILING) $@ cost-of-oop/target

$(DECLARATIONS): $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterDeclarations $@

$(SITES): $(CLASSPATH)
	java -Xss16m -Xmx8g -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterCallSites $@

paper: paper/main.pdf

paper/tmp/declared-%.tex: $(DECLARATIONS) $(LIBRARIES) $(SITES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperDeclarations declared-$* $(DECLARATIONS) $(LIBRARIES) $(SITES) $@

paper/tmp/sites-%.tex: $(DECLARATIONS) $(LIBRARIES) $(SITES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperDeclarations sites-$* $(DECLARATIONS) $(LIBRARIES) $(SITES) $@

paper/tmp/workload-%.tex: $(wildcard $(PROFILING)/*/*.jmx) $(wildcard $(PROFILING)/*/method-list-cpu.csv) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperWorkloads $* $(PROFILING) $@

paper/tmp/selection-%.tex: $(SELECTION) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperSelection $* $(SELECTION) $@

paper/tmp/excluded-%.tex: $(wildcard $(PROFILING)/*/method-list-cpu.csv) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperExclusions $* $(PROFILING) $@

paper/tmp/programs.tex: $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperPrograms $@

paper/tmp/bytecode-procedural.tex: $(EXAMPLE)
	mkdir -p paper/tmp
	java -cp "cost-of-oop/target/classes:$$(cat $(EXAMPLE))" example.Bytecode cost-of-oop/target/classes $@ example.Procedural

paper/tmp/bytecode-object-oriented.tex: $(EXAMPLE)
	mkdir -p paper/tmp
	java -cp "cost-of-oop/target/classes:$$(cat $(EXAMPLE))" example.Bytecode cost-of-oop/target/classes $@ example.ObjectOriented 'example.ObjectOriented$$Foo' 'example.ObjectOriented$$Bar'

paper/tmp/procedural.java: cost-of-oop/src/main/java/example/Procedural.java
	mkdir -p paper/tmp
	sed -e '/^package /d' -e '/^\/\*\*/,/^ \*\//d' -e '/./,$$!d' $< > $@

paper/tmp/object-oriented.java: cost-of-oop/src/main/java/example/ObjectOriented.java
	mkdir -p paper/tmp
	sed -e '/^package /d' -e '/^\/\*\*/,/^ \*\//d' -e '/./,$$!d' $< > $@

paper/tmp/example-%.tex: $(TIMINGS) $(EXAMPLE)
	mkdir -p paper/tmp
	java -cp "cost-of-oop/target/classes:$$(cat $(EXAMPLE))" example.Paper $* $< $@

paper/tmp/%.tex: $(LIBRARIES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.Paper $* $< $@

paper/main.pdf: paper/main.tex $(wildcard paper/tex/*.tex) paper/main.bib paper/lipics-v2021.cls $(TEX)
	latexmk -cd -pdf -interaction=nonstopmode -halt-on-error paper/main.tex

clean:
	latexmk -cd -C paper/main.tex
	rm -rf paper/tmp paper/main.vtc $(LIBRARIES) $(VERIFICATION) $(DECLARATIONS) $(SITES) $(SELECTION)
	mvn -f cost-of-oop/pom.xml -B -q clean
	mvn -f $(FILTER)/pom.xml -B -q clean
