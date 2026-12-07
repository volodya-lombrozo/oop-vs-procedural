#!/usr/bin/env bash
## Starts the network server of Apache Derby, unpacked into CACHE, with the JVM flags in
## FLAGS, on the port in PORT, so that it keeps its databases in the current directory.
set -e -o pipefail
read -r -a options <<< "${FLAGS}"
exec java "${options[@]}" -jar "${CACHE}/db-derby-10.16.1.1-bin/lib/derbyrun.jar" server start -p "${PORT}"
