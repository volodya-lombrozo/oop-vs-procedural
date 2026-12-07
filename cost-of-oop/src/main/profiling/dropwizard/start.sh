#!/usr/bin/env bash
## Starts the Dropwizard example built next to this script, with the JVM flags in FLAGS,
## so that its admin connector, which the plan loads, listens on the port in PORT, and its
## application connector on any port that the kernel picks.
set -e -o pipefail
read -r -a options <<< "${FLAGS}"
exec java "${options[@]}" "-Ddw.server.adminConnectors[0].port=${PORT}" \
  "-Ddw.server.applicationConnectors[0].port=0" \
  -jar "$(dirname "$0")/dropwizard-example/target/dropwizard-1.0-SNAPSHOT.jar" server
