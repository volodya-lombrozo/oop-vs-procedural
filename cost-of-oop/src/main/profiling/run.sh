#!/usr/bin/env bash
## Runs one program under the load of one JMeter plan and measures it in one window.
## It starts the program, with the JVM flags in FLAGS and the port in PORT, inside a fresh
## working directory, waits for the port, starts JMeter with the port in its property "port",
## waits until JMeter has gone once through its plan, which it knows when the label of the
## first sample comes back (a JTL file whose header has no column label stops the run), then
## waits WARMUP seconds more, marks the start of the window, waits WINDOW seconds, marks its
## end, waits for the agent to write its files, and stops both processes.
## It fails when the window that the agent wrote is more than a second longer or shorter than
## WINDOW: it is longer when the machine was suspended in the middle of it, since the timer of
## sleep stands still while the machine is suspended.
## It fails as well when a request failed inside that window, by the rule of Run.requests() in
## oop-statistics-filter, which refuses such a window too, but only after the last run: a sample
## is inside the window when its time stamp is between the two stamps of the window, both
## included, and it failed when its "success" is anything but "true". The samples are CSV
## records, where quotes may hold commas, quotes, and line breaks, as the messages of failed
## samples do. A sample without a time stamp fails the run, since nobody can tell whether it
## is inside the window. JMeter writes a sample when its request ends, so before it judges the
## samples the script waits until each of the threads that the plan starts, as its elements
## ThreadGroup.num_threads count them, has written a sample that ended after the window: a
## thread makes one request at a time, so every request that it started inside the window has
## then ended and is in the file. The plans give up on a request after 30 seconds, but nothing
## ends a request to Derby when the server stops answering, so the script fails when a thread
## has still not ended its request after 35 checks of the file, a second apart, and fails at
## once when the plan starts no thread.
## It fails too when no sample is inside that window, which Run.requests() refuses as well, and
## when JMeter is not alive at the start or at the end of the window, since the load stopped then.
## When GRAALVM holds the home of a GraalVM, the start script, and nothing else, finds the
## java of that home first in its path and in JAVA_HOME, with two more flags ahead of FLAGS:
## one that a JVM without Graal refuses, and one that makes Graal say, in the log of the
## program, which compiler it is and where it was loaded from. The run fails as soon as the
## port is open unless that log says that Graal compiles from its native library, since Graal
## as Java code would allocate on the heap that we measure; the line that says so is printed.
## A JVM that is not Graal ignores the properties that set the options of Graal, so without
## this check a run on a wrong JVM would look like a run on Graal.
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
threads=$(awk -F '[<>]' '/"ThreadGroup.num_threads"/ { sum += $3 } END { print sum + 0 }' "${plan}")
if [ "${threads}" -eq 0 ]; then
  echo "The plan ${plan} of ${start} starts no thread of JMeter" >&2
  exit 1
fi
jvm=(PORT="${port}")
if [ -n "${GRAALVM}" ]; then
  if [ ! -x "${GRAALVM}/bin/java" ]; then
    echo "There is no ${GRAALVM}/bin/java, so we cannot run ${start} on Graal" >&2
    exit 1
  fi
  jvm+=(
    JAVA_HOME="${GRAALVM}" PATH="${GRAALVM}/bin:${PATH}"
    FLAGS="-XX:+UseJVMCICompiler -Djdk.graal.ShowConfiguration=info ${FLAGS}"
  )
fi
rm -rf "${prefix}.work"
rm -f "${prefix}".{log,jtl,jmeter.log,start,stop,window.csv,sites.csv,methods.csv}
mkdir -p "${prefix}.work"
cd "${prefix}.work"
env "${jvm[@]}" "${start}" > "${prefix}.log" 2>&1 &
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
if [ -n "${GRAALVM}" ] && ! grep -m 1 'Using "Graal .*" loaded from a Native Image shared library' "${prefix}.log"; then
  echo "The JVM of ${start} does not compile with the Graal of ${GRAALVM}, see ${prefix}.log" >&2
  exit 1
fi
"${JMETER}/bin/jmeter" -n -t "${plan}" -l "${prefix}.jtl" -j "${prefix}.jmeter.log" \
  -Jport="${port}" -Jjmeterengine.nongui.port=0 \
  -Jjmeter.save.saveservice.autoflush=true > /dev/null 2>&1 &
load=$!
looped() {
  [ -e "${prefix}.jtl" ] || return 1
  awk -F, -v script="${start}" '
    NR == 1 { for (i = 1; i <= NF; i++) if ($i == "label") column = i; next }
    NR == 2 && !column {
      printf "The header of %s has no column label, so we cannot tell when JMeter went once through the plan of %s\n",
        FILENAME, script
      refused = 1
      exit 2
    }
    NR == 2 { first = $column }
    $column == first { seen++ }
    END {
      if (refused) exit 2
      exit !(seen > 1)
    }
  ' "${prefix}.jtl" >&2 || {
    [ $? -eq 1 ] || exit 1
    return 1
  }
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
if ! kill -0 "${load}" 2> /dev/null; then
  echo "JMeter stopped before the window of ${start} opened, see ${prefix}.jmeter.log" >&2
  exit 1
fi
touch "${prefix}.start"
sleep "${WINDOW}"
touch "${prefix}.stop"
if ! kill -0 "${load}" 2> /dev/null; then
  echo "JMeter stopped before the window of ${start} closed, see ${prefix}.jmeter.log" >&2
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
  echo "The window of ${start} lasted ${length} seconds instead of ${WINDOW}" >&2
  exit 1
fi
judged() {
  awk -F, -v script="${start}" -v threads="${threads}" '
    function judge(record, line,    cell, count, quoted, at, char, stamp) {
      if (record ~ /"/) {
        count = 1
        for (at = 1; at <= length(record); at++) {
          char = substr(record, at, 1)
          if (char == "\"" && quoted && substr(record, at + 1, 1) == "\"") {
            cell[count] = cell[count] char
            at++
          } else if (char == "\"") {
            quoted = !quoted
          } else if (char == "," && !quoted) {
            count++
          } else {
            cell[count] = cell[count] char
          }
        }
      } else {
        count = split(record, cell, ",")
      }
      if (line == 1) {
        for (at = 1; at <= count; at++) column[cell[at]] = at
        return
      }
      stamp = cell[column["timeStamp"]]
      if (stamp !~ /^[0-9]+$/) {
        printf "The sample in line %d of %s has no time stamp, so we cannot check the window of %s\n",
          line, FILENAME, script
        refused = 1
        exit 1
      }
      if (stamp + cell[column["elapsed"]] > stop && !(cell[column["threadName"]] in ended)) {
        ended[cell[column["threadName"]]] = 1
        settled++
      }
      if (stamp + 0 < start || stamp + 0 > stop) return
      inside++
      if (cell[column["success"]] != "true") {
        printf "The request \047%s\047 failed inside the window of %s, see line %d of %s\n",
          cell[column["label"]], script, line, FILENAME
        refused = 1
        exit 1
      }
    }
    FILENAME == ARGV[1] {
      if (FNR == 2) {
        start = $1 + 0
        stop = $2 + 0
      }
      next
    }
    {
      if (pending) {
        record = record "\n" $0
      } else {
        record = $0
        line = FNR
      }
      pending = (pending + gsub(/"/, "&")) % 2
      if (!pending) judge(record, line)
    }
    END {
      if (refused) exit 1
      if (pending) judge(record, line)
      if (settled < threads) exit 3
      if (!inside) {
        printf "JMeter recorded no request inside the window of %s, see %s\n", script, ARGV[2]
        exit 1
      }
    }
  ' "${prefix}.window.csv" "${prefix}.jtl" >&2
}
for attempt in $(seq 1 35); do
  verdict=0
  judged || verdict=$?
  if [ "${verdict}" -ne 3 ]; then
    exit "${verdict}"
  fi
  if [ "${attempt}" -eq 35 ]; then
    echo "A request of JMeter did not end in 30 seconds after the window of ${start} closed, see ${prefix}.jtl" >&2
    exit 1
  fi
  sleep 1
done
