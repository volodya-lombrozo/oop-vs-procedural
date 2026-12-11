#!/usr/bin/env bash
## Starts Jetty, unpacked into CACHE, with the JVM flags in FLAGS, on the port in PORT, on a
## fresh base in the current directory that deploys the Showcase of Apache Struts, the WAR
## file that the Struts team publishes, which the build keeps in CACHE, under the context
## path "/showcase".
set -e -o pipefail
read -r -a options <<< "${FLAGS}"
jetty="${CACHE}/jetty-home-10.0.15"
java -jar "${jetty}/start.jar" "jetty.base=${PWD}" --add-modules=server,http,deploy,jsp
cp "${CACHE}/struts2-showcase-6.1.2.war" webapps/showcase.war
exec java "${options[@]}" -jar "${jetty}/start.jar" "jetty.base=${PWD}" "jetty.home=${jetty}" \
  "jetty.http.port=${PORT}"
