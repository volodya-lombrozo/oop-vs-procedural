#!/usr/bin/env bash
## Starts the Micronaut example built next to this script, with the JVM flags in FLAGS, on
## the port in PORT.
set -e -o pipefail
read -r -a options <<< "${FLAGS}"
exec java "${options[@]}" "-Dmicronaut.server.port=${PORT}" -jar "$(dirname "$0")/micronaut-example/target/demo-0.1.jar"
