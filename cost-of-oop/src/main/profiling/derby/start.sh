#!/usr/bin/env bash
## Starts the network server of Apache Derby, unpacked into CACHE, with the JVM flags in
## FLAGS, on the port in PORT, so that it keeps its databases in the current directory.
## Before that, it creates the database "jmeter" there, with the table TEST of 1000 rows,
## whose keys run from 1 to 1000 and whose names are ten characters long, so that the plan
## reads and rewrites rows that exist and the table never grows. It fills the table in a
## JVM of its own, without FLAGS, which stops before the server starts.
set -e -o pipefail
lib="${CACHE}/db-derby-10.16.1.1-bin/lib"
{
  echo "CONNECT 'jdbc:derby:jmeter;create=true';"
  echo "AUTOCOMMIT OFF;"
  echo "CREATE TABLE TEST (ID INT NOT NULL PRIMARY KEY, NAME VARCHAR(255));"
  for id in $(seq 1 1000); do
    printf "INSERT INTO TEST VALUES (%d, 'name%06d');\n" "${id}" "${id}"
  done
  echo "COMMIT;"
  echo "SELECT COUNT(*) FROM TEST;"
  echo "CONNECT 'jdbc:derby:jmeter;shutdown=true';"
} > fill.sql
java -jar "${lib}/derbyrun.jar" ij fill.sql > fill.log 2>&1
if ! grep -q '^1000 *$' fill.log || awk '/ERROR/ && !/08006/ { bad = 1 } END { exit !bad }' fill.log; then
  echo "Derby did not fill the table TEST with 1000 rows, see $(pwd)/fill.log" >&2
  exit 1
fi
read -r -a options <<< "${FLAGS}"
exec java "${options[@]}" -jar "${lib}/derbyrun.jar" server start -p "${PORT}"
