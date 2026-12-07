#!/usr/bin/env bash
## Prints a TCP port of 127.0.0.1 that no program holds, as the kernel picks it, so that
## the programs we measure and their parts never wait for a port that another one holds.
set -e -o pipefail
exec python3 -c 'import socket; s = socket.socket(); s.bind(("127.0.0.1", 0)); print(s.getsockname()[1])'
