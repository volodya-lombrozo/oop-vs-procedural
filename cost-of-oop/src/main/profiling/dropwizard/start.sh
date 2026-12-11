#!/usr/bin/env bash
## Starts the example application of Dropwizard, built in CACHE from the sources of
## Dropwizard, with the JVM flags in FLAGS, so that its first application connector listens
## on the port in PORT and every other connector on a port that the kernel picks.
## It runs the configuration that the example ships, and points only its database and its
## log file into the current directory.
## Before that, it creates the database with the migrations of the example and fills the
## table PEOPLE with the rows of fill.sql, so that the plan reads rows that exist and the
## table never grows. Both steps run in JVMs of their own, without FLAGS, which stop before
## the server starts.
set -e -o pipefail
example="${CACHE}/dropwizard/dropwizard-example"
jar="${example}/target/dropwizard-example-4.0.1.jar"
cp "${example}/example.yml" "${example}/example.keystore" .
settings=(
  "-Ddw.database.url=jdbc:h2:./example"
  "-Ddw.logging.appenders[1].currentLogFilename=./application.log"
  "-Ddw.logging.appenders[1].archivedLogFilenamePattern=./application-%d{yyyy-MM-dd}-%i.log.gz"
)
java "${settings[@]}" -jar "${jar}" db migrate example.yml > migrate.log 2>&1
java -cp "${jar}" org.h2.tools.RunScript -url jdbc:h2:./example -user sa -password sa \
  -script "$(dirname "$0")/fill.sql" -showResults > fill.log 2>&1
if ! grep -q '^--> 10$' fill.log; then
  echo "The example of Dropwizard did not fill the table PEOPLE with 10 rows, see $(pwd)/fill.log" >&2
  exit 1
fi
read -r -a options <<< "${FLAGS}"
exec java "${options[@]}" "${settings[@]}" \
  "-Ddw.server.applicationConnectors[0].port=${PORT}" \
  "-Ddw.server.applicationConnectors[1].port=0" \
  "-Ddw.server.adminConnectors[0].port=0" \
  "-Ddw.server.adminConnectors[1].port=0" \
  -jar "${jar}" server example.yml
