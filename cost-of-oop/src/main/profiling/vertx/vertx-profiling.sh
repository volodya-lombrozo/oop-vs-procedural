#!/usr/bin/env bash
## How to build application jar see
## ./vert-x-example/README.md
export JMETER_PLAN="Vert-X.jmx"
export APPLICATION_JAR="./vert-x-example/target/vertx-starter-1.0.0-SNAPSHOT-fat.jar"
../jar-profiling.sh
