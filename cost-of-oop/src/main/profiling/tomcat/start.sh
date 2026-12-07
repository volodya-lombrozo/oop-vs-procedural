#!/usr/bin/env bash
## Starts Apache Tomcat, unpacked into CACHE, with the JVM flags in FLAGS, on a fresh copy
## of its configuration and its bundled web applications in the current directory, so that
## its connector listens on the port in PORT and it opens no port for its shutdown command.
set -e -o pipefail
tomcat="${CACHE}/apache-tomcat-10.1.8"
cp -R "${tomcat}/conf" "${tomcat}/webapps" .
sed -e 's/port="8005"/port="-1"/' -e "s/port=\"8080\"/port=\"${PORT}\"/" \
  "${tomcat}/conf/server.xml" > conf/server.xml
mkdir -p logs temp work
CATALINA_BASE="${PWD}" CATALINA_OPTS="${FLAGS}" exec "${tomcat}/bin/catalina.sh" run
