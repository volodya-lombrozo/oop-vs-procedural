#!/usr/bin/env bash
## Waits for the agent to write the window of one run and checks how long the window lasted,
## once the run has marked the end of the window, so that run.sh and solo.sh judge their
## windows by one rule.
## Both of them source it rather than run it, so that it waits in their own shell, in the
## foreground of their terminal, and its exit ends them and runs their trap; it assigns the
## variables prefix, program, and length of the shell that sources it.
## It waits up to 600 seconds for the agent to write the window, and fails when the window is
## more than a second longer or shorter than WINDOW: it is longer when the machine was suspended
## in the middle of it, since the timer of sleep stands still while the machine is suspended.
## Usage: . window.sh <prefix> <program>, or window.sh <prefix> <program> on its own, where the
## program says in the messages which program ran.
## The environment must hold WINDOW.
set -e -o pipefail
prefix=$1
program=$2
if [ -z "${WINDOW+x}" ]; then
  echo "The variable WINDOW is not set, so we cannot check the window of ${program}" >&2
  exit 1
fi
for _ in $(seq 1 600); do
  if [ -e "${prefix}.window.csv" ]; then
    break
  fi
  sleep 1
done
if [ ! -e "${prefix}.window.csv" ]; then
  echo "The agent did not write ${prefix}.window.csv in 600 seconds, see ${prefix}.log" >&2
  exit 1
fi
length=$(awk -F, -v window="${WINDOW}" '
  NR == 2 { span = ($2 - $1) / 1000 }
  END { if (span < window - 1 || span > window + 1) printf "%.3f\n", span }
' "${prefix}.window.csv")
if [ -n "${length}" ]; then
  echo "The window of ${program} lasted ${length} seconds instead of ${WINDOW}" >&2
  exit 1
fi
