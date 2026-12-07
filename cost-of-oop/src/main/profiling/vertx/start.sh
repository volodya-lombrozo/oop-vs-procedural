#!/usr/bin/env bash
## Starts the Vert.X example built next to this script, with the JVM flags in FLAGS, on the
## port in PORT.
set -e -o pipefail
read -r -a options <<< "${FLAGS}"
exec java "${options[@]}" "-Dhttp.port=${PORT}" -jar "$(dirname "$0")/vert-x-example/target/vertx-starter-1.0.0-SNAPSHOT-fat.jar"
