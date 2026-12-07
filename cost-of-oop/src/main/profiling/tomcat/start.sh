#!/usr/bin/env bash
## Starts Apache Tomcat, unpacked into CACHE, with the JVM flags in FLAGS, on a fresh copy
## of its configuration and its bundled web applications in the current directory.
set -e -o pipefail
tomcat="${CACHE}/apache-tomcat-10.1.8"
cp -R "${tomcat}/conf" "${tomcat}/webapps" .
mkdir -p logs temp work
CATALINA_BASE="${PWD}" CATALINA_OPTS="${FLAGS}" exec "${tomcat}/bin/catalina.sh" run
