#!/usr/bin/env bash
## Starts the "web API service" example of the Vert.x team, a manager of transactions that
## the build compiled into CACHE, with the JVM flags in FLAGS, on the port in PORT, which
## the example reads from the property "http.port" after the build changed that one line
## of it. It logs through the logback.xml next to this script, at the level INFO.
set -e -o pipefail
read -r -a options <<< "${FLAGS}"
example="${CACHE}/vertx-examples/web-api-service-example/target"
exec java "${options[@]}" "-Dhttp.port=${PORT}" \
  "-Dlogback.configurationFile=$(dirname "$0")/logback.xml" \
  -cp "${example}/classes:${example}/lib/*" io.vertx.core.Launcher run \
  io.vertx.examples.webapiservice.WebApiServiceExampleMainVerticle
