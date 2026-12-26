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
SNAPSHOT := $(FILTER)/selection-snapshot.csv
EXAMPLE := cost-of-oop/target/classpath.txt
BYTES := cost-of-oop/target/example.properties
TEX := $(addprefix paper/,$(sort $(shell grep -ohE 'tmp/[a-z0-9.-]+\.(tex|java)' paper/main.tex paper/tex/*.tex)))
PREMISES := paper/premises.txt
PREMISED := $(addprefix paper/tmp/,$(addsuffix .tex,$(sort $(shell grep -E '^ *[-a-z0-9]' $(PREMISES) | grep -oE '[a-z][a-z0-9.-]*'))))

# How many seconds each program serves its load before we start to measure it:
WARMUP := 5
# How many seconds we measure each program, in each of its runs:
WINDOW := 5
# How many times we run each program in each of its six modes:
REPEATS := 5

AGENT := agent/target/agent.jar
RUNS := runs
CACHE := $(HOME)/.cache/oop-experiment
JMETER_VERSION := 5.6.3
JMETER := $(CACHE)/apache-jmeter-$(JMETER_VERSION)
GROOVY := groovy groovy-datetime groovy-dateutil groovy-jmx groovy-json groovy-jsr223 groovy-sql groovy-templates groovy-xml
APPS := derby kafka tomcat spring-mvc struts micronaut vertx dropwizard
MODES := probed plain noescape graal graal-noescape
# The home of the GraalVM whose JVM runs the programs in the modes "graal" and "graal-noescape",
# so that Graal compiles them instead of C2; every other mode and every other command stays on
# the java of the path, whatever this variable holds, and the target "jdk" checks that JAVA_HOME
# holds the JDK of that java, since the launchers of Kafka and Tomcat take their JVM from it:
GRAALVM_HOME ?=
TURNS := $(shell seq 1 $(REPEATS))
# The runs of every program in the mode $(1), one for each turn:
series = $(foreach app,$(APPS),$(foreach turn,$(TURNS),$(RUNS)/$(app)/$(1)-$(turn).window.csv))
# The runs with escape analysis and the runs without it, under C2 and under Graal, take turns,
# so that whatever changes on the machine while a program is measured touches all kinds of
# runs alike:
MEASURES := $(foreach app,$(APPS),$(foreach turn,$(TURNS),$(foreach mode,$(MODES),$(RUNS)/$(app)/$(mode)-$(turn).window.csv)))
TRACED := $(call series,traced)
VERIFIED := $(foreach kind,half instances statics,$(RUNS)/verification-$(kind)/traced-1.window.csv)
EXPERIMENTS := $(MEASURES) $(TRACED) $(VERIFIED)
# A change of a knob above changes the name of this file, which is then newer than every
# measurement, so that Make measures all programs again with the new knobs:
KNOBS := $(RUNS)/knobs-$(WARMUP)-$(WINDOW)-$(REPEATS)
DISPATCH := $(FILTER)/target/dispatch.csv
ALLOCATIONS := $(FILTER)/target/allocations.csv
SELFLESS := $(FILTER)/target/selfless.csv
DISPOSABLE := $(FILTER)/target/disposable.csv
CASES := $(FILTER)/target/cases.json
# How many cases of RQ2 we draw from the allocation sites that ran, the same number from each
# program, and the seed of the draw, so that the same runs always give the same cases:
SAMPLE := 320
SEED := 173

export CACHE WARMUP WINDOW
# A shell that points this variable at Homebrew makes Java load the libzip of Homebrew instead
# of its own, and then every Java program fails as soon as it reads a compressed JAR file:
unexport DYLD_LIBRARY_PATH

# Make prints no command it runs, so each recipe ends with this one line about the file it has
# made and how many seconds it took, which is all we need to see in a run that takes hours:
summary = printf '👍🏻 %s is ready in %ds\n' '$(strip $@ $(call place,$@))' "$${SECONDS}"

# The place of the file $(1) among all the runs of the experiments, such as "(15/163)", or
# nothing when the file is not a run, so that the line about each run tells how far they are:
place = $(foreach i,$(shell seq 1 $(words $(EXPERIMENTS))),$(if $(filter $(1),$(word $(i),$(EXPERIMENTS))),($(i)/$(words $(EXPERIMENTS)))))

.PHONY: all jdk graalvm profiling experiments ultimate aggregation snapshot paper clean

# The two checks of the JVMs go first, so that a wrong JAVA_HOME or a missing GRAALVM_HOME
# stops Make before its downloads, its builds, and its runs:
all: jdk graalvm profiling experiments aggregation paper

# Stops Make unless every program would start on the JDK of the java of the path, in every
# mode but the two of Graal; jdk.sh says what it demands and why. Every run depends on this
# check by order alone, so the check goes before a run and never makes a run stale:
jdk:
	$(PROFILING)/jdk.sh

$(EXPERIMENTS) paper/tmp/runs-java.tex: | jdk

# The measurements that the final copy of the paper reports, which take about twenty-five hours.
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

$(BYTES): $(EXAMPLE)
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

# Downloads the archive at the URL $(1) into the cache and unpacks it there. The archive goes
# to a file first, since a retry into a pipe would hand "tar" the same bytes twice. The largest
# archive has 106 megabytes and "archive.apache.org" is slow, so a try may take 20 minutes,
# while a connection that does not open in 30 seconds, or is slower than 10 kilobytes per
# second for a minute, ends its try at once; all tries of one archive end within 40 minutes:
fetch = curl -sSfL --retry 3 --retry-all-errors --retry-max-time 1200 --connect-timeout 30 --speed-limit 10240 --speed-time 60 --max-time 1200 -o $(CACHE)/$(notdir $(1)) $(1); tar xzf $(CACHE)/$(notdir $(1)) -C $(CACHE); rm $(CACHE)/$(notdir $(1))

$(JMETER)/bin/ApacheJMeter.jar:
	mkdir -p $(CACHE)
	$(call fetch,https://archive.apache.org/dist/jmeter/binaries/apache-jmeter-$(JMETER_VERSION).tgz)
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
	$(call fetch,$(2))
	touch $$@
	$$(summary)
endef
$(eval $(call unpack,db-derby-10.16.1.1-bin/lib/derbyrun.jar,https://archive.apache.org/dist/db/derby/db-derby-10.16.1.1/db-derby-10.16.1.1-bin.tar.gz))
$(eval $(call unpack,kafka_2.13-3.4.0/bin/kafka-server-start.sh,https://archive.apache.org/dist/kafka/3.4.0/kafka_2.13-3.4.0.tgz))
$(eval $(call unpack,apache-tomcat-10.1.8/bin/catalina.sh,https://archive.apache.org/dist/tomcat/tomcat-10/v10.1.8/bin/apache-tomcat-10.1.8.tar.gz))
$(eval $(call unpack,jetty-home-10.0.15/start.jar,https://repo1.maven.org/maven2/org/eclipse/jetty/jetty-home/10.0.15/jetty-home-10.0.15.tar.gz))

# The JDK whose compiler builds the four programs below, by its vendor, its VM, and its build.
# The file changes only when that JDK changes, and then all four programs go stale, so that no
# program runs on one JDK while its classes come from the compiler of another. Its recipe runs
# on every call of Make, even with "-n", after "jdk" has checked that JAVA_HOME, from which
# Maven takes its compiler, holds the JDK of the java of the path. The first file it writes is
# dated 1980, so that programs which are already built count as built by the JDK of today:
COMPILER := $(CACHE)/compiler.txt

$(COMPILER): jdk
	+mkdir -p $(CACHE)
	"$${JAVA_HOME}/bin/java" -XshowSettings:properties -version 2>&1 | sed -n -e 's/^ *java.vendor = //p' -e 's/^ *java.vm.name = //p' -e 's/^ *java.runtime.version = //p' > $@.new
	test -s $@.new || { echo "The java of $${JAVA_HOME} reports no vendor, VM, or build, so we cannot tell which JDK compiles the programs" >&2; exit 1; }
	if [ ! -e $@ ]; then
	  touch -t 198001010000 $@.new
	  mv $@.new $@
	elif cmp -s $@.new $@; then
	  rm $@.new
	else
	  mv $@.new $@
	  $(summary)
	fi

$(CACHE)/spring-petclinic/target/spring-petclinic-3.0.0-SNAPSHOT.jar: $(COMPILER)
	test -d $(CACHE)/spring-petclinic || git -c http.lowSpeedLimit=10240 -c http.lowSpeedTime=60 clone -q https://github.com/spring-projects/spring-petclinic.git $(CACHE)/spring-petclinic
	git -C $(CACHE)/spring-petclinic checkout -q e8e37b35c3c1f8c49582b8bcaa53df957729ec33
	mvn -f $(CACHE)/spring-petclinic/pom.xml -B -q -DskipTests clean package
	$(summary)

# Checks out the commit $(3) of the Git repository $(2) into the directory $(1) of the cache,
# fetching that commit alone, without the history behind it. The commands stand apart, since
# "bash -e" ignores a failure inside an "&&" list, and a fetch that stays slower than 10
# kilobytes per second for a minute fails, as a download by "curl" does:
checkout = mkdir -p $(CACHE)/$(1); git -C $(CACHE)/$(1) init -q; git -c http.lowSpeedLimit=10240 -c http.lowSpeedTime=60 -C $(CACHE)/$(1) fetch -q --depth 1 $(2) $(3); git -C $(CACHE)/$(1) checkout -q -f FETCH_HEAD

SHOWCASE := $(CACHE)/struts2-showcase-6.1.2.war
LAUNCH := $(CACHE)/micronaut-launch/classes/io/micronaut/starter/netty/Application.class
TRANSACTIONS := $(CACHE)/vertx-examples/web-api-service-example/target/classes/io/vertx/examples/webapiservice/WebApiServiceExampleMainVerticle.class
PEOPLE := $(CACHE)/dropwizard/dropwizard-example/target/dropwizard-example-4.0.1.jar

# The Struts team publishes its Showcase as a WAR file, which we deploy as it is:
$(SHOWCASE):
	mkdir -p $(CACHE)
	mvn -q -B dependency:copy -Dartifact=org.apache.struts:struts2-showcase:6.1.2:war -DoutputDirectory=$(CACHE)
	touch $@
	$(summary)

# The Gradle build of Micronaut Launch 3.9.3 does not run on the JDK that we use, so the
# POM next to its start script builds its web module with Maven, from the sources at the
# tag v3.9.3 and from the libraries of Launch that the Micronaut team published:
$(LAUNCH): $(PROFILING)/micronaut/pom.xml $(COMPILER)
	$(call checkout,micronaut-starter,https://github.com/micronaut-projects/micronaut-starter.git,e895287a0b5da8de760c4561abef1e5c2d649450)
	mvn -f $(PROFILING)/micronaut/pom.xml -B -q -Dlaunch=$(CACHE)/micronaut-starter/starter-web-netty -Doutput=$(CACHE)/micronaut-launch clean compile dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=$(CACHE)/micronaut-launch/lib
	touch $@
	$(summary)

# The example fixes its port in its source, which is the only line of it that we change,
# and its POM is too old to pack a JAR with the Maven of today, so we stop at its classes.
# The compiler of the JDK that we use processes annotations only when asked to:
$(TRANSACTIONS): $(COMPILER)
	$(call checkout,vertx-examples,https://github.com/vert-x3/vertx-examples.git,e43a2ab0890d91f4ce82ba32e82c993dcfff6056)
	verticle=$(CACHE)/vertx-examples/web-api-service-example/src/main/java/io/vertx/examples/webapiservice/WebApiServiceExampleMainVerticle.java
	sed 's/setPort(8080)/setPort(Integer.getInteger("http.port"))/' "$${verticle}" > "$${verticle}.new"
	mv "$${verticle}.new" "$${verticle}"
	grep -q 'setPort(Integer.getInteger("http.port"))' "$${verticle}"
	JDK_JAVAC_OPTIONS=-proc:full mvn -f $(CACHE)/vertx-examples/web-api-service-example/pom.xml -B -q -Dmaven.compiler.fork=true clean compile dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=$(CACHE)/vertx-examples/web-api-service-example/target/lib
	touch $@
	$(summary)

$(PEOPLE): $(COMPILER)
	$(call checkout,dropwizard,https://github.com/dropwizard/dropwizard.git,cfd9586186870ec9d078988c6d6a521d8756eafe)
	mvn -f $(CACHE)/dropwizard/dropwizard-example/pom.xml -B -q -DskipTests clean package
	touch $@
	$(summary)

PROGRAM_derby := $(CACHE)/db-derby-10.16.1.1-bin/lib/derbyrun.jar $(JMETER)/lib/derbyclient-10.16.1.1.jar
PROGRAM_kafka := $(CACHE)/kafka_2.13-3.4.0/bin/kafka-server-start.sh $(JMETER)/lib/kafka-clients-3.4.0.jar $(JMETER)/lib/groovy-3.0.25.jar
PROGRAM_tomcat := $(CACHE)/apache-tomcat-10.1.8/bin/catalina.sh
PROGRAM_spring-mvc := $(CACHE)/spring-petclinic/target/spring-petclinic-3.0.0-SNAPSHOT.jar
PROGRAM_struts := $(CACHE)/jetty-home-10.0.15/start.jar $(SHOWCASE)
PROGRAM_micronaut := $(LAUNCH)
PROGRAM_vertx := $(TRANSACTIONS) $(PROFILING)/vertx/logback.xml
PROGRAM_dropwizard := $(PEOPLE) $(PROFILING)/dropwizard/fill.sql

$(foreach app,$(APPS),$(eval $(foreach mode,$(MODES) traced,$(foreach turn,$(TURNS),$(RUNS)/$(app)/$(mode)-$(turn).window.csv)): $(PROGRAM_$(app)) $(PROFILING)/$(app)/start.sh $(wildcard $(PROFILING)/$(app)/*.jmx)))

# Runs the program $(1) once under the agent in the mode $(3), with the extra JVM flags
# $(4), on a port that no other program holds, and writes the files of the run under the
# prefix $(2). The program runs on the JVM of the GraalVM whose home is $(5), and on the java
# of the path when $(5) is empty, whatever GRAALVM the environment holds:
run = mkdir -p $(RUNS)/$(1) && JMETER=$(JMETER) GRAALVM="$(5)" FLAGS="$(4) -javaagent:$(abspath $(AGENT))=$(3),$(abspath $(RUNS)/$(1)/$(2))" $(PROFILING)/run.sh $(abspath $(PROFILING)/$(1)/start.sh) $(abspath $(wildcard $(PROFILING)/$(1)/*.jmx)) "$$($(PROFILING)/port.sh)" $(abspath $(RUNS)/$(1)/$(2))

$(call series,probed): $(RUNS)/%.window.csv: $(AGENT) $(JMETER)/bin/ApacheJMeter.jar $(PROFILING)/run.sh $(PROFILING)/window.sh $(KNOBS)
	$(call run,$(*D),$(*F),sites,)
	$(summary)

$(call series,plain): $(RUNS)/%.window.csv: $(AGENT) $(JMETER)/bin/ApacheJMeter.jar $(PROFILING)/run.sh $(PROFILING)/window.sh $(KNOBS)
	$(call run,$(*D),$(*F),bytes,)
	$(summary)

# The flag below turns off the escape analysis of C2 and, with it, the aggressive elimination
# of boxing (AggressiveUnboxing), which HotSpot allows only with escape analysis; no other flag
# of C2 changes, though without escape analysis C2 also inlines constructors, boxing methods,
# and methods that return an iterator less readily:
$(call series,noescape): $(RUNS)/%.window.csv: $(AGENT) $(JMETER)/bin/ApacheJMeter.jar $(PROFILING)/run.sh $(PROFILING)/window.sh $(KNOBS)
	$(call run,$(*D),$(*F),bytes,-XX:-DoEscapeAnalysis)
	$(summary)

# The Java release of the JVM that the command $(1) starts, such as 24.0.2:
release = $(1) -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.version = //p'

# Stops Make before a run on Graal while nobody has said where its GraalVM is, or while that
# GraalVM is of another Java release than the java of the path, on which C2 runs, since the
# paper compares the two compilers on one release; the runs on Graal depend on this check by
# order alone, as every run depends on "jdk":
graalvm:
	test -n "$(GRAALVM_HOME)" || { echo "The variable GRAALVM_HOME is not set, so we cannot run the programs on Graal" >&2; exit 1; }
	test "$$($(call release,java))" = "$$($(call release,"$(GRAALVM_HOME)/bin/java"))" || { echo "The java of the path and the java of $(GRAALVM_HOME) are not of one Java release, so we cannot run the programs on Graal" >&2; exit 1; }

$(call series,graal) $(call series,graal-noescape) paper/tmp/runs-graal.tex: | graalvm

# Graal has one escape analysis, the partial one, which also removes the objects that escape
# on no branch, so the flag below turns off all escape analysis of the methods that Graal
# compiles, as -XX:-DoEscapeAnalysis does under C2; it also turns off the early read
# elimination that Graal runs in the same phase, and it does not reach the snippets of Graal
# itself; run.sh adds the flags that prove that Graal compiles the program:
$(call series,graal): $(RUNS)/%.window.csv: $(AGENT) $(JMETER)/bin/ApacheJMeter.jar $(PROFILING)/run.sh $(PROFILING)/window.sh $(KNOBS)
	$(call run,$(*D),$(*F),bytes,,$(abspath $(GRAALVM_HOME)))
	$(summary)

$(call series,graal-noescape): $(RUNS)/%.window.csv: $(AGENT) $(JMETER)/bin/ApacheJMeter.jar $(PROFILING)/run.sh $(PROFILING)/window.sh $(KNOBS)
	$(call run,$(*D),$(*F),bytes,-Djdk.graal.PartialEscapeAnalysis=false,$(abspath $(GRAALVM_HOME)))
	$(summary)

$(TRACED): $(RUNS)/%.window.csv: $(AGENT) $(JMETER)/bin/ApacheJMeter.jar $(PROFILING)/run.sh $(PROFILING)/window.sh $(KNOBS)
	$(call run,$(*D),$(*F),methods,)
	$(summary)

# The verification programs need no load, so they run once each, alone, under the agent:
$(RUNS)/verification-%/traced-1.window.csv: cost-of-oop/target/verification-half.jar $(AGENT) $(PROFILING)/solo.sh $(PROFILING)/window.sh $(KNOBS)
	mkdir -p $(RUNS)/verification-$*
	FLAGS="-javaagent:$(abspath $(AGENT))=methods,$(abspath $(RUNS)/verification-$*/traced-1)" $(PROFILING)/solo.sh $(abspath cost-of-oop/target/verification-$*.jar) $(abspath $(RUNS)/verification-$*/traced-1)
	$(summary)

aggregation: $(LIBRARIES) $(VERIFICATION) $(DECLARATIONS) $(SITES) $(SELECTION) $(DISPATCH) $(ALLOCATIONS) $(SELFLESS) $(DISPOSABLE) $(CASES)

$(CLASSPATH): $(FILTER)/pom.xml $(shell find $(FILTER)/src -name '*.java')
	mvn -f $(FILTER)/pom.xml -B -q test dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
	touch $@
	$(summary)

$(LIBRARIES): $(TRACED) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterLibraries $(RUNS) $(REPEATS) $@
	$(summary)

# No build asks GitHub for the stars and forks of the frameworks: they come from $(SNAPSHOT),
# which we keep in Git, so that the same commit always gives the same table in the paper:
$(SELECTION): $(SNAPSHOT) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterSelection $(SNAPSHOT) $@
	$(summary)

# Only this target, on which no other target depends, asks the API of GitHub again, with the
# token in GITHUB_TOKEN if one is set. It replaces $(SNAPSHOT) with the numbers of today only
# when every answer has arrived, and then it is up to us to commit the file:
snapshot: $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterSnapshot $(SNAPSHOT)
	printf '👍🏻 %s is refreshed in %ds\n' '$(SNAPSHOT)' "$${SECONDS}"

$(VERIFICATION): $(VERIFIED) cost-of-oop/target/verification-half.jar $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterVerificationApplications $(RUNS) $@ cost-of-oop/target cost-of-oop/src/main/java
	$(summary)

$(DECLARATIONS): $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterDeclarations $@
	$(summary)

$(DISPATCH): $(MEASURES) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterDispatch $(RUNS) $(REPEATS) $@
	$(summary)

$(ALLOCATIONS): $(MEASURES) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterAllocations $(RUNS) $(REPEATS) $@
	$(summary)

# The instance methods of every library that never load "this", next to the calls of the
# traced runs that reached them:
$(SELFLESS): $(TRACED) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterSelfless $(RUNS) $(REPEATS) $@
	$(summary)

# The allocation sites of every library whose object serves one call and is dropped, next to
# the allocations of the probed runs that they made:
$(DISPOSABLE): $(call series,probed) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterDisposable $(RUNS) $(REPEATS) $@
	$(summary)

# The cases of RQ2: allocation sites that ran, drawn at random from every program, each with
# the source of the class whose object it allocates and of the member that allocates it:
$(CASES): $(call series,probed) $(CLASSPATH)
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.FilterCases $(RUNS) $(REPEATS) $(SEED) $(SAMPLE) $@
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

paper/tmp/selfless-%.tex: $(SELFLESS) $(LIBRARIES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperSelfless selfless-$* $(SELFLESS) $(LIBRARIES) $@
	$(summary)

paper/tmp/disposable-%.tex: $(DISPOSABLE) $(LIBRARIES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperDisposable disposable-$* $(DISPOSABLE) $(LIBRARIES) $@
	$(summary)

paper/tmp/workload-%.tex: $(wildcard $(PROFILING)/*/*.jmx) $(TRACED) $(MEASURES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperWorkloads $* $(PROFILING) $(RUNS) $(REPEATS) $@
	$(summary)

paper/tmp/dispatch-%.tex: $(DISPATCH) $(ALLOCATIONS) $(LIBRARIES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperRuns dispatch-$* $(DISPATCH) $(ALLOCATIONS) $(LIBRARIES) $@
	$(summary)

paper/tmp/allocation-%.tex: $(DISPATCH) $(ALLOCATIONS) $(LIBRARIES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperRuns allocation-$* $(DISPATCH) $(ALLOCATIONS) $(LIBRARIES) $@
	$(summary)

# The numbers behind the answers of the paper under several floors of distinct methods:
paper/tmp/floor-%.tex: $(DECLARATIONS) $(LIBRARIES) $(SITES) $(DISPATCH) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperFloors floor-$* $(DECLARATIONS) $(LIBRARIES) $(SITES) $(DISPATCH) $@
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

paper/tmp/runs-graal.tex: $(MEASURES)
	mkdir -p paper/tmp
	"$(GRAALVM_HOME)/bin/java" -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.vendor.version = //p' | sed 's/$$/%/' > $@
	test -s $@
	$(summary)

paper/tmp/runs-os.tex: $(MEASURES) $(TRACED)
	mkdir -p paper/tmp
	printf '%s %s (%s)%%\n' "$$(uname -s)" "$$(uname -r | cut -d- -f1)" "$$(uname -m)" | sed 's/_/\\_/g' > $@
	$(summary)

paper/tmp/selection-%.tex: $(SELECTION) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperSelection $* $(SELECTION) $@
	$(summary)

paper/tmp/excluded-%.tex: $(TRACED) $(LIBRARIES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperExclusions $* $(RUNS) $(REPEATS) $(LIBRARIES) $@
	$(summary)

paper/tmp/programs.tex: $(LIBRARIES) $(CLASSPATH)
	mkdir -p paper/tmp
	java -cp "$(FILTER)/target/classes:$$(cat $(CLASSPATH))" filter.PaperPrograms $(LIBRARIES) $@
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

paper/tmp/example-%.tex: $(BYTES) $(EXAMPLE)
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
	rm -rf paper/tmp paper/main.vtc paper/latexmk.log $(LIBRARIES) $(VERIFICATION) $(DECLARATIONS) $(SITES) $(SELECTION) $(DISPATCH) $(ALLOCATIONS) $(SELFLESS) $(DISPOSABLE) $(CASES) runs
	mvn -f cost-of-oop/pom.xml -B -q clean
	mvn -f $(FILTER)/pom.xml -B -q clean
	mvn -f agent/pom.xml -B -q clean
	echo '👍🏻 Everything that make generates is deleted'
