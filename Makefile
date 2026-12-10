.ONESHELL:
.SHELLFLAGS := -e -o pipefail -c
SHELL := bash
.DELETE_ON_ERROR:
.DEFAULT_GOAL := all
.SILENT:
MAKEFLAGS += --no-print-directory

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
PREMISES := paper/premises.txt
PREMISED := $(addprefix paper/tmp/,$(addsuffix .tex,$(sort $(shell grep -E '^ *[-a-z0-9]' $(PREMISES) | grep -oE '[a-z][a-z0-9.-]*'))))

# How many seconds each program serves its load before we start to measure it:
WARMUP := 5
# How many seconds we measure each program, in each of its runs:
WINDOW := 5
# How many times we run each program to count the entries into its methods:
REPEATS := 5

AGENT := agent/target/agent.jar
RUNS := runs
CACHE := $(HOME)/.cache/oop-experiment
JMETER_VERSION := 5.6.3
JMETER := $(CACHE)/apache-jmeter-$(JMETER_VERSION)
GROOVY := groovy groovy-datetime groovy-dateutil groovy-jmx groovy-json groovy-jsr223 groovy-sql groovy-templates groovy-xml
APPS := derby kafka tomcat spring-mvc struts micronaut vertx dropwizard
MODES := probed plain noescape
MEASURES := $(foreach app,$(APPS),$(foreach mode,$(MODES),$(RUNS)/$(app)/$(mode).window.csv))
TRACES := $(addprefix traced-,$(shell seq 1 $(REPEATS)))
TRACED := $(foreach app,$(APPS),$(foreach trace,$(TRACES),$(RUNS)/$(app)/$(trace).window.csv))
VERIFIED := $(foreach kind,half instances statics,$(RUNS)/verification-$(kind)/traced-1.window.csv)
EXPERIMENTS := $(MEASURES) $(TRACED) $(VERIFIED)
# A change of a knob above changes the name of this file, which is then newer than every
# measurement, so that Make measures all programs again with the new knobs:
KNOBS := $(RUNS)/knobs-$(WARMUP)-$(WINDOW)-$(REPEATS)
DISPATCH := $(FILTER)/target/dispatch.csv
ALLOCATIONS := $(FILTER)/target/allocations.csv

export CACHE WARMUP WINDOW
# A shell that points this variable at Homebrew makes Java load the libzip of Homebrew instead
# of its own, and then every Java program fails as soon as it reads a compressed JAR file:
unexport DYLD_LIBRARY_PATH

# Make prints no command it runs, so each recipe ends with this one line about the file it has
# made and how many seconds it took, which is all we need to see in a run that takes hours:
summary = printf '👍🏻 %s is ready in %ds\n' '$(strip $@ $(call place,$@))' "$${SECONDS}"

# The place of the file $(1) among all the runs of the experiments, such as "(15/67)", or
# nothing when the file is not a run, so that the line about each run tells how far they are:
place = $(foreach i,$(shell seq 1 $(words $(EXPERIMENTS))),$(if $(filter $(1),$(word $(i),$(EXPERIMENTS))),($(i)/$(words $(EXPERIMENTS)))))

.PHONY: all profiling experiments ultimate aggregation paper clean

all: profiling experiments aggregation paper

# The measurements that the final copy of the paper reports, which take about seven hours.
# The warm-up is long because escape analysis acts only in methods that C2 has compiled,
# and the request path of Spring had not reached C2 after 30 seconds of its load:
ultimate:
	$(MAKE) all WARMUP=300 WINDOW=60
	printf '👍🏻 The ultimate experiments are done in %ds\n' "$${SECONDS}"

profiling: cost-of-oop/target/verification-half.jar

cost-of-oop/target/verification-half.jar: cost-of-oop/pom.xml $(shell find cost-of-oop/src/main/java cost-of-oop/src/test -name '*.java')
	mvn -f cost-of-oop/pom.xml -B -q -Pverification package
	$(summary)

$(EXAMPLE): cost-of-oop/pom.xml $(shell find cost-of-oop/src/main/java cost-of-oop/src/test -name '*.java')
	mvn -f cost-of-oop/pom.xml -B -q test dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
	touch $@
	$(summary)

$(TIMINGS): $(EXAMPLE)
	java -cp "cost-of-oop/target/classes:$$(cat $(EXAMPLE))" example.Measure $@
	$(summary)

experiments: $(EXPERIMENTS)

$(AGENT): agent/pom.xml $(shell find agent/src -name '*.java')
	mvn -f agent/pom.xml -B -q package
	touch $@
	$(summary)

$(KNOBS):
	mkdir -p $(RUNS)
	find $(RUNS) -maxdepth 1 -name 'knobs-*' -delete
	touch $@
	$(summary)

$(JMETER)/bin/ApacheJMeter.jar:
	mkdir -p $(CACHE)
	curl -sSfL https://archive.apache.org/dist/jmeter/binaries/apache-jmeter-$(JMETER_VERSION).tgz | tar xz -C $(CACHE)
	touch $@
	$(summary)

# Groovy 3.0.20, which JMeter bundles, cannot read the classes of Java 24, and the plan of
# Kafka sends its messages from a Groovy script:
$(JMETER)/lib/groovy-3.0.25.jar: $(JMETER)/bin/ApacheJMeter.jar
	for name in $(GROOVY); do
	  mvn -q -B dependency:copy -Dartifact=org.codehaus.groovy:$${name}:3.0.25 -DoutputDirectory=$(JMETER)/lib
	done
	find $(JMETER)/lib -maxdepth 1 -name 'groovy*-3.0.20.jar' -delete
	touch $@
	$(summary)

$(JMETER)/lib/kafka-clients-3.4.0.jar: $(JMETER)/bin/ApacheJMeter.jar
	mvn -q -B dependency:copy -Dartifact=org.apache.kafka:kafka-clients:3.4.0 -DoutputDirectory=$(JMETER)/lib
	touch $@
	$(summary)

$(JMETER)/lib/derbyclient-10.16.1.1.jar: $(JMETER)/bin/ApacheJMeter.jar
	for name in derbyclient derbyshared derbytools; do
	  mvn -q -B dependency:copy -Dartifact=org.apache.derby:$${name}:10.16.1.1 -DoutputDirectory=$(JMETER)/lib
	done
	touch $@
	$(summary)

define unpack
$(CACHE)/$(1):
	mkdir -p $(CACHE)
	curl -sSfL $(2) | tar xz -C $(CACHE)
	touch $$@
	$$(summary)
endef
$(eval $(call unpack,db-derby-10.16.1.1-bin/lib/derbyrun.jar,https://archive.apache.org/dist/db/derby/db-derby-10.16.1.1/db-derby-10.16.1.1-bin.tar.gz))
$(eval $(call unpack,kafka_2.13-3.4.0/bin/kafka-server-start.sh,https://archive.apache.org/dist/kafka/3.4.0/kafka_2.13-3.4.0.tgz))
$(eval $(call unpack,apache-tomcat-10.1.8/bin/catalina.sh,https://archive.apache.org/dist/tomcat/tomcat-10/v10.1.8/bin/apache-tomcat-10.1.8.tar.gz))
$(eval $(call unpack,jetty-home-10.0.15/start.jar,https://repo1.maven.org/maven2/org/eclipse/jetty/jetty-home/10.0.15/jetty-home-10.0.15.tar.gz))

$(CACHE)/spring-petclinic/target/spring-petclinic-3.0.0-SNAPSHOT.jar:
	test -d $(CACHE)/spring-petclinic || git clone -q https://github.com/spring-projects/spring-petclinic.git $(CACHE)/spring-petclinic
	git -C $(CACHE)/spring-petclinic checkout -q e8e37b35c3c1f8c49582b8bcaa53df957729ec33
	mvn -f $(CACHE)/spring-petclinic/pom.xml -B -q -DskipTests package
	$(summary)

define example
$(PROFILING)/$(1)/target/$(2): $(PROFILING)/$(1)/pom.xml $$(shell find $(PROFILING)/$(1)/src -type f)
	mvn -f $(PROFILING)/$(1)/pom.xml -B -q -DskipTests package
	touch $$@
	$$(summary)
endef
$(eval $(call example,struts/apache-struts-example,basic-struts.war))
$(eval $(call example,micronaut/micronaut-example,demo-0.1.jar))
$(eval $(call example,vertx/vert-x-example,vertx-starter-1.0.0-SNAPSHOT-fat.jar))
$(eval $(call example,dropwizard/dropwizard-example,dropwizard-1.0-SNAPSHOT.jar))

PROGRAM_derby := $(CACHE)/db-derby-10.16.1.1-bin/lib/derbyrun.jar $(JMETER)/lib/derbyclient-10.16.1.1.jar
PROGRAM_kafka := $(CACHE)/kafka_2.13-3.4.0/bin/kafka-server-start.sh $(JMETER)/lib/kafka-clients-3.4.0.jar $(JMETER)/lib/groovy-3.0.25.jar
PROGRAM_tomcat := $(CACHE)/apache-tomcat-10.1.8/bin/catalina.sh
PROGRAM_spring-mvc := $(CACHE)/spring-petclinic/target/spring-petclinic-3.0.0-SNAPSHOT.jar
PROGRAM_struts := $(CACHE)/jetty-home-10.0.15/start.jar $(PROFILING)/struts/apache-struts-example/target/basic-struts.war
PROGRAM_micronaut := $(PROFILING)/micronaut/micronaut-example/target/demo-0.1.jar
PROGRAM_vertx := $(PROFILING)/vertx/vert-x-example/target/vertx-starter-1.0.0-SNAPSHOT-fat.jar
PROGRAM_dropwizard := $(PROFILING)/dropwizard/dropwizard-example/target/dropwizard-1.0-SNAPSHOT.jar

$(foreach app,$(APPS),$(eval $(foreach mode,$(MODES) $(TRACES),$(RUNS)/$(app)/$(mode).window.csv): $(PROGRAM_$(app)) $(PROFILING)/$(app)/start.sh $(wildcard $(PROFILING)/$(app)/*.jmx)))

# Runs the program $(1) once under the agent in the mode $(3), with the extra JVM flags
# $(4), on a port that no other program holds, and writes the files of the run under the
# prefix $(2):
run = mkdir -p $(RUNS)/$(1) && JMETER=$(JMETER) FLAGS="$(4) -javaagent:$(abspath $(AGENT))=$(3),$(abspath $(RUNS)/$(1)/$(2))" $(PROFILING)/run.sh $(abspath $(PROFILING)/$(1)/start.sh) $(abspath $(wildcard $(PROFILING)/$(1)/*.jmx)) "$$($(PROFILING)/port.sh)" $(abspath $(RUNS)/$(1)/$(2))

$(RUNS)/%/probed.window.csv: $(AGENT) $(JMETER)/bin/ApacheJMeter.jar $(PROFILING)/run.sh $(KNOBS)
	$(call run,$*,probed,sites,)
	$(summary)

$(RUNS)/%/plain.window.csv: $(AGENT) $(JMETER)/bin/ApacheJMeter.jar $(PROFILING)/run.sh $(KNOBS)
	$(call run,$*,plain,bytes,)
	$(summary)

$(RUNS)/%/noescape.window.csv: $(AGENT) $(JMETER)/bin/ApacheJMeter.jar $(PROFILING)/run.sh $(KNOBS)
	$(call run,$*,noescape,bytes,-XX:-DoEscapeAnalysis)
	$(summary)

$(TRACED): $(RUNS)/%.window.csv: $(AGENT) $(JMETER)/bin/ApacheJMeter.jar $(PROFILING)/run.sh $(KNOBS)
	$(call run,$(*D),$(*F),methods,)
	$(summary)

# The verification programs need no load, so they run once each, alone, under the agent:
$(RUNS)/verification-%/traced-1.window.csv: cost-of-oop/target/verification-half.jar $(AGENT) $(PROFILING)/solo.sh $(KNOBS)
	mkdir -p $(RUNS)/verification-$*
	FLAGS="-javaagent:$(abspath $(AGENT))=methods,$(abspath $(RUNS)/verification-$*/traced-1)" $(PROFILING)/solo.sh $(abspath cost-of-oop/target/verification-$*.jar) $(abspath $(RUNS)/verification-$*/traced-1)
	$(summary)

aggregation: $(LIBRARIES) $(VERIFICATION) $(DECLARATIONS) $(SITES) $(SELECTION) $(DISPATCH) $(ALLOCATIONS)

$(CLASSPATH): $(FILTER)/pom.xml $(shell find $(FILTER)/src -name '*.java')
	mvn -f $(FILTER)/pom.xml -B -q test dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
	touch $@
	$(summary)

$(LIBRARIES): $(TRACED) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterLibraries $(RUNS) $(REPEATS) $@
	$(summary)

$(SELECTION): $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterSelection $@
	$(summary)

$(VERIFICATION): $(VERIFIED) cost-of-oop/target/verification-half.jar $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterVerificationApplications $(RUNS) $@ cost-of-oop/target
	$(summary)

$(DECLARATIONS): $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterDeclarations $@
	$(summary)

$(DISPATCH): $(MEASURES) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterDispatch $(RUNS) $@
	$(summary)

$(ALLOCATIONS): $(MEASURES) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterAllocations $(RUNS) $@
	$(summary)

$(SITES): $(CLASSPATH)
	java -XX:+UnlockExperimentalVMOptions -XX:hashCode=2 -Xss16m -Xmx8g -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterCallSites $@
	$(summary)

paper: paper/main.pdf

paper/tmp/declared-%.tex: $(DECLARATIONS) $(LIBRARIES) $(SITES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperDeclarations declared-$* $(DECLARATIONS) $(LIBRARIES) $(SITES) $@
	$(summary)

paper/tmp/sites-%.tex: $(DECLARATIONS) $(LIBRARIES) $(SITES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperDeclarations sites-$* $(DECLARATIONS) $(LIBRARIES) $(SITES) $@
	$(summary)

paper/tmp/workload-%.tex: $(wildcard $(PROFILING)/*/*.jmx) $(TRACED) $(MEASURES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperWorkloads $* $(PROFILING) $(RUNS) $(REPEATS) $@
	$(summary)

paper/tmp/dispatch-%.tex: $(DISPATCH) $(ALLOCATIONS) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperRuns dispatch-$* $(DISPATCH) $(ALLOCATIONS) $@
	$(summary)

paper/tmp/allocation-%.tex: $(DISPATCH) $(ALLOCATIONS) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperRuns allocation-$* $(DISPATCH) $(ALLOCATIONS) $@
	$(summary)

paper/tmp/runs-warmup.tex: $(KNOBS)
	mkdir -p paper/tmp
	printf '%s%%\n' $(WARMUP) > $@
	$(summary)

paper/tmp/runs-window.tex: $(KNOBS)
	mkdir -p paper/tmp
	printf '%s%%\n' $(WINDOW) > $@
	$(summary)

paper/tmp/runs-repeats.tex: $(KNOBS)
	mkdir -p paper/tmp
	printf '%s%%\n' $(REPEATS) > $@
	$(summary)

paper/tmp/runs-jmeter.tex: $(JMETER)/bin/ApacheJMeter.jar
	mkdir -p paper/tmp
	printf '%s%%\n' $(JMETER_VERSION) > $@
	$(summary)

paper/tmp/runs-java.tex: $(MEASURES) $(TRACED)
	mkdir -p paper/tmp
	java -XshowSettings:properties -version 2>&1 | sed -n -e 's/^ *java.vm.name = //p' -e 's/^ *java.vm.version = //p' | paste -sd ' ' - | sed 's/$$/%/' > $@
	$(summary)

paper/tmp/runs-os.tex: $(MEASURES) $(TRACED)
	mkdir -p paper/tmp
	printf '%s %s (%s)%%\n' "$$(uname -s)" "$$(uname -r)" "$$(uname -m)" | sed 's/_/\\_/g' > $@
	$(summary)

paper/tmp/selection-%.tex: $(SELECTION) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperSelection $* $(SELECTION) $@
	$(summary)

paper/tmp/excluded-%.tex: $(TRACED) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperExclusions $* $(RUNS) $(REPEATS) $@
	$(summary)

paper/tmp/programs.tex: $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperPrograms $@
	$(summary)

paper/tmp/bytecode-procedural.tex: $(EXAMPLE)
	mkdir -p paper/tmp
	java -cp "cost-of-oop/target/classes:$$(cat $(EXAMPLE))" example.Bytecode cost-of-oop/target/classes $@ example.Procedural
	$(summary)

paper/tmp/bytecode-object-oriented.tex: $(EXAMPLE)
	mkdir -p paper/tmp
	java -cp "cost-of-oop/target/classes:$$(cat $(EXAMPLE))" example.Bytecode cost-of-oop/target/classes $@ example.ObjectOriented 'example.ObjectOriented$$Foo' 'example.ObjectOriented$$Bar'
	$(summary)

paper/tmp/procedural.java: cost-of-oop/src/main/java/example/Procedural.java
	mkdir -p paper/tmp
	sed -e '/^package /d' -e '/^\/\*\*/,/^ \*\//d' -e '/./,$$!d' $< > $@
	$(summary)

paper/tmp/object-oriented.java: cost-of-oop/src/main/java/example/ObjectOriented.java
	mkdir -p paper/tmp
	sed -e '/^package /d' -e '/^\/\*\*/,/^ \*\//d' -e '/./,$$!d' $< > $@
	$(summary)

paper/tmp/example-%.tex: $(TIMINGS) $(EXAMPLE)
	mkdir -p paper/tmp
	java -cp "cost-of-oop/target/classes:$$(cat $(EXAMPLE))" example.Paper $* $< $@
	$(summary)

paper/tmp/%.tex: $(LIBRARIES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.Paper $* $< $@
	$(summary)

# The paper builds only while every premise in $(PREMISES) holds, since some of its sentences
# rest on the numbers that Make generates:
paper/main.pdf: paper/main.tex $(wildcard paper/tex/*.tex) paper/main.bib paper/lipics-v2021.cls $(TEX) $(PREMISES) $(PREMISED) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperPremises $(PREMISES) paper/tmp
	if ! latexmk -cd -pdf -interaction=nonstopmode -halt-on-error paper/main.tex > paper/latexmk.log 2>&1; then
	  cat paper/latexmk.log >&2
	  exit 1
	fi
	$(summary)

clean:
	latexmk -cd -C paper/main.tex
	rm -rf paper/tmp paper/main.vtc paper/latexmk.log $(LIBRARIES) $(VERIFICATION) $(DECLARATIONS) $(SITES) $(SELECTION) $(DISPATCH) $(ALLOCATIONS) runs
	mvn -f cost-of-oop/pom.xml -B -q clean
	mvn -f $(FILTER)/pom.xml -B -q clean
	mvn -f agent/pom.xml -B -q clean
	echo '👍🏻 Everything that make generates is deleted'
