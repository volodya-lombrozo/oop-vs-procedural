#!/bin/bash
set -e
set -x
ls -alh /workdir
find /workdir -type f -name '*java' -exec cccc --lang=java --outdir=/workdir/cccc {} +
