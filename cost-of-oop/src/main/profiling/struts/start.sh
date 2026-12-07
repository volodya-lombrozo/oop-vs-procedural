#!/usr/bin/env bash
## Starts Jetty, unpacked into CACHE, with the JVM flags in FLAGS, on the port in PORT, on a
## fresh base in the current directory that deploys the Struts example built next to this
## script.
set -e -o pipefail
read -r -a options <<< "${FLAGS}"
jetty="${CACHE}/jetty-home-10.0.15"
java -jar "${jetty}/start.jar" "jetty.base=${PWD}" --add-modules=server,http,deploy,jsp
cp "$(dirname "$0")/apache-struts-example/target/basic-struts.war" webapps/
exec java "${options[@]}" -jar "${jetty}/start.jar" "jetty.base=${PWD}" "jetty.home=${jetty}" \
  "jetty.http.port=${PORT}"
