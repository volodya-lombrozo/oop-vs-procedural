#!/usr/bin/env bash
## Runs one program that needs no load and measures it in one window.
## It starts the JAR of the program, with the JVM flags in FLAGS, inside a fresh working
## directory, waits WARMUP seconds, marks the start of the window, waits WINDOW seconds, marks
## its end, waits for the agent to write its files, and stops the program.
## It fails when the window that the agent wrote is more than a second longer or shorter than
## WINDOW: it is longer when the machine was suspended in the middle of it, since the timer of
## sleep stands still while the machine is suspended.
## Usage: solo.sh <jar> <prefix>, both paths absolute.
## The environment must hold WARMUP, WINDOW, and FLAGS.
set -e -o pipefail -m
jar=$1
prefix=$2
for name in WARMUP WINDOW FLAGS; do
  if [ -z "${!name+x}" ]; then
    echo "The variable ${name} is not set, so we cannot run ${jar}" >&2
    exit 1
  fi
done
case "${prefix}" in
  /*) ;;
  *)
    echo "The prefix '${prefix}' of ${jar} is not an absolute path" >&2
    exit 1
    ;;
esac
rm -rf "${prefix}.work"
rm -f "${prefix}".{log,start,stop,window.csv,sites.csv,methods.csv}
mkdir -p "${prefix}.work"
cd "${prefix}.work"
read -r -a options <<< "${FLAGS}"
java "${options[@]}" -jar "${jar}" > "${prefix}.log" 2>&1 &
app=$!
halt() {
  kill -TERM -- "-${app}" 2> /dev/null || true
  for _ in $(seq 1 30); do
    kill -0 "${app}" 2> /dev/null || break
    sleep 1
  done
  kill -KILL -- "-${app}" 2> /dev/null || true
}
trap halt EXIT
sleep "${WARMUP}"
if ! kill -0 "${app}" 2> /dev/null; then
  echo "The program ${jar} stopped before its window opened, see ${prefix}.log" >&2
  exit 1
fi
touch "${prefix}.start"
sleep "${WINDOW}"
touch "${prefix}.stop"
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
  echo "The window of ${jar} lasted ${length} seconds instead of ${WINDOW}" >&2
  exit 1
fi
