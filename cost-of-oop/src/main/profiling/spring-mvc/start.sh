#!/usr/bin/env bash
## Starts Spring PetClinic, the sample application of the Spring team, built in CACHE, with
## the JVM flags in FLAGS, on the port in PORT.
set -e -o pipefail
read -r -a options <<< "${FLAGS}"
exec java "${options[@]}" -jar "${CACHE}/spring-petclinic/target/spring-petclinic-3.0.0-SNAPSHOT.jar" \
  "--server.port=${PORT}"
