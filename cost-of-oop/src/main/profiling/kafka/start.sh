#!/usr/bin/env bash
## Starts ZooKeeper and then the broker of Apache Kafka, both unpacked into CACHE, with the
## JVM flags in FLAGS given to the broker alone, so that both keep their data and logs in
## the current directory, the broker listens on the port in PORT, and ZooKeeper on any
## port that no other program holds.
set -e -o pipefail
kafka="${CACHE}/kafka_2.13-3.4.0"
export LOG_DIR="${PWD}/logs"
zookeeper=$("$(dirname "$0")/../port.sh")
printf 'dataDir=%s/zookeeper\nclientPort=%s\nmaxClientCnxns=0\nadmin.enableServer=false\n' "${PWD}" "${zookeeper}" > zookeeper.properties
"${kafka}/bin/zookeeper-server-start.sh" zookeeper.properties > zookeeper.log 2>&1 &
for _ in $(seq 1 60); do
  if (echo > "/dev/tcp/127.0.0.1/${zookeeper}") 2> /dev/null; then
    break
  fi
  sleep 1
done
KAFKA_OPTS="${FLAGS}" exec "${kafka}/bin/kafka-server-start.sh" "${kafka}/config/server.properties" \
  --override "log.dirs=${PWD}/kafka-logs" --override "listeners=PLAINTEXT://:${PORT}" \
  --override "zookeeper.connect=localhost:${zookeeper}"
