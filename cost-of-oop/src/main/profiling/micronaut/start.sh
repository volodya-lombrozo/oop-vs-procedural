#!/usr/bin/env bash
## Starts Micronaut Launch, the service of the Micronaut team that generates projects, whose
## web module the build compiled into CACHE next to its libraries, with the JVM flags in
## FLAGS, on the port in PORT.
## The configuration of Launch refuses to start without the credentials of its GitHub
## application, which no request of the plan reaches, so they hold a placeholder.
set -e -o pipefail
read -r -a options <<< "${FLAGS}"
launch="${CACHE}/micronaut-launch"
export GITHUB_OAUTH_APP_CLIENT_ID=absent
export GITHUB_OAUTH_APP_CLIENT_SECRET=absent
exec java "${options[@]}" "-Dmicronaut.server.port=${PORT}" -cp "${launch}/classes:${launch}/lib/*" \
  io.micronaut.starter.netty.Application
