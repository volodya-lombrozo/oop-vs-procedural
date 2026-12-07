#!/usr/bin/env bash
## Starts the Dropwizard example built next to this script, with the JVM flags in FLAGS.
set -e -o pipefail
read -r -a options <<< "${FLAGS}"
exec java "${options[@]}" -jar "$(dirname "$0")/dropwizard-example/target/dropwizard-1.0-SNAPSHOT.jar" server
