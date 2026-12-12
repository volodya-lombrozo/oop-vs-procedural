#!/usr/bin/env bash
## Runs one program under the load of one JMeter plan and measures it in one window.
## It starts the program, with the JVM flags in FLAGS and the port in PORT, inside a fresh
## working directory, waits for the port, starts JMeter with the port in its property "port",
## waits until JMeter has gone once through its plan, which it knows when the label of the
## first sample comes back, then waits WARMUP seconds more, marks the start of the window,
## waits WINDOW seconds, marks its end, waits for the agent to write its files, and stops
## both processes.
## It fails when the window that the agent wrote is more than a second longer or shorter than
## WINDOW: it is longer when the machine was suspended in the middle of it, since the timer of
## sleep stands still while the machine is suspended.
## Usage: run.sh <start script> <plan> <port> <prefix>, all paths absolute.
## The environment must hold JMETER, the home of JMeter, and WARMUP, WINDOW, and FLAGS.
set -e -o pipefail -m
start=$1
plan=$2
port=$3
prefix=$4
for name in JMETER WARMUP WINDOW FLAGS; do
  if [ -z "${!name+x}" ]; then
    echo "The variable ${name} is not set, so we cannot run ${start}" >&2
    exit 1
  fi
done
if [ -z "${port}" ]; then
  echo "The port of ${start} is empty, so we cannot run it" >&2
  exit 1
fi
if (echo > "/dev/tcp/127.0.0.1/${port}") 2> /dev/null; then
  echo "The port ${port} is busy before ${start} starts" >&2
  exit 1
fi
case "${prefix}" in
  /*) ;;
  *)
    echo "The prefix '${prefix}' of ${start} is not an absolute path" >&2
    exit 1
    ;;
esac
rm -rf "${prefix}.work"
rm -f "${prefix}".{log,jtl,jmeter.log,start,stop,window.csv,sites.csv,methods.csv}
mkdir -p "${prefix}.work"
cd "${prefix}.work"
PORT="${port}" "${start}" > "${prefix}.log" 2>&1 &
app=$!
load=
halt() {
  for pid in ${load} ${app}; do
    kill -TERM -- "-${pid}" 2> /dev/null || true
  done
  for _ in $(seq 1 30); do
    kill -0 "${app}" 2> /dev/null || break
    sleep 1
  done
  for pid in ${load} ${app}; do
    kill -KILL -- "-${pid}" 2> /dev/null || true
  done
}
trap halt EXIT
for _ in $(seq 1 300); do
  if (echo > "/dev/tcp/127.0.0.1/${port}") 2> /dev/null; then
    break
  fi
  if ! kill -0 "${app}" 2> /dev/null; then
    echo "The program of ${start} stopped before it opened the port ${port}, see ${prefix}.log" >&2
    exit 1
  fi
  sleep 1
done
if ! (echo > "/dev/tcp/127.0.0.1/${port}") 2> /dev/null; then
  echo "The program of ${start} did not open the port ${port} in 300 seconds, see ${prefix}.log" >&2
  exit 1
fi
"${JMETER}/bin/jmeter" -n -t "${plan}" -l "${prefix}.jtl" -j "${prefix}.jmeter.log" \
  -Jport="${port}" -Jjmeterengine.nongui.port=0 \
  -Jjmeter.save.saveservice.autoflush=true > /dev/null 2>&1 &
load=$!
looped() {
  [ -e "${prefix}.jtl" ] && awk -F, '
    NR == 1 { for (i = 1; i <= NF; i++) if ($i == "label") column = i; next }
    NR == 2 { first = $column }
    $column == first { seen++ }
    END { exit !(seen > 1) }
  ' "${prefix}.jtl"
}
for _ in $(seq 1 600); do
  if looped; then
    break
  fi
  if ! kill -0 "${load}" 2> /dev/null; then
    echo "JMeter stopped before it went once through the plan of ${start}, see ${prefix}.jmeter.log" >&2
    exit 1
  fi
  sleep 1
done
if ! looped; then
  echo "JMeter did not go once through the plan of ${start} in 600 seconds, see ${prefix}.jmeter.log" >&2
  exit 1
fi
sleep "${WARMUP}"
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
  echo "The window of ${start} lasted ${length} seconds instead of ${WINDOW}" >&2
  exit 1
fi
