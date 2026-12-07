#!/usr/bin/env bash
## Starts the Micronaut example built next to this script, with the JVM flags in FLAGS.
set -e -o pipefail
read -r -a options <<< "${FLAGS}"
exec java "${options[@]}" -jar "$(dirname "$0")/micronaut-example/target/demo-0.1.jar"
