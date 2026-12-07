#!/usr/bin/env bash
## Starts the official Spring guide "Building a RESTful Web Service", built in CACHE, with
## the JVM flags in FLAGS, on the port in PORT.
set -e -o pipefail
read -r -a options <<< "${FLAGS}"
exec java "${options[@]}" -jar "${CACHE}/gs-rest-service/complete/target/rest-service-complete-0.0.1-SNAPSHOT.jar" \
  "--server.port=${PORT}"
