#!/usr/bin/env bash
## Checks that every program we measure would start on one JDK, that of the java of the path.
## Six start scripts call the java of the path, while the launchers of Kafka and Tomcat take
## the JVM of JAVA_HOME, the launcher of Tomcat prefers that of JRE_HOME, and with neither set
## it asks macOS for a JDK, which need not be that of the path. So the script fails unless
## JAVA_HOME is set, JRE_HOME is not, and the java of JAVA_HOME starts the same JDK as the java
## of the path.
## It compares the directories that the two JVMs report as their "java.home", resolved to real
## directories, and not the two files: the java of the path may be a link or a launcher that
## picks a JDK by itself, as /usr/bin/java of macOS does, and the JVM alone knows which JDK has
## started. It does not compare versions either, since two builds of one Java release, from
## two vendors, are two JDKs.
## It also fails when that JDK compiles with Graal by default, as a GraalVM does, since the
## modes that measure C2 would then measure Graal, where -XX:-DoEscapeAnalysis does nothing.
## Usage: jdk.sh, with no arguments.
set -e -o pipefail
if [ -n "${JRE_HOME}" ]; then
  echo "The variable JRE_HOME is set to ${JRE_HOME}, so Tomcat would run on its JVM, whatever the java of the path is" >&2
  exit 1
fi
if [ -z "${JAVA_HOME}" ]; then
  echo "The variable JAVA_HOME is not set, so Kafka and Tomcat may run on another JDK than the java of the path" >&2
  exit 1
fi
if [ ! -x "${JAVA_HOME}/bin/java" ]; then
  echo "There is no ${JAVA_HOME}/bin/java, so Kafka and Tomcat cannot run on the JDK of JAVA_HOME" >&2
  exit 1
fi
home() {
  local reported
  reported=$("$1" -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.home = //p')
  if [ ! -d "${reported}" ]; then
    echo "The JVM of $1 reports no directory as its java.home, so we cannot tell which JDK it starts" >&2
    exit 1
  fi
  cd -P "${reported}"
  pwd -P
}
path=$(home java)
kept=$(home "${JAVA_HOME}/bin/java")
if [ "${path}" != "${kept}" ]; then
  echo "The java of the path starts the JDK in ${path}, while JAVA_HOME holds the JDK in ${kept}, so the programs would run on two JDKs" >&2
  exit 1
fi
if [ -n "$(java -XX:+UnlockExperimentalVMOptions -XX:+PrintFlagsFinal -version 2>&1 | sed -n '/UseJVMCICompiler *= *true/p')" ]; then
  echo "The java of the path starts the JDK in ${path}, which compiles with Graal by default, so the modes of C2 would measure Graal" >&2
  exit 1
fi
