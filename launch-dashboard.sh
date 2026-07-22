#!/usr/bin/env bash
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
cd "$SCRIPT_DIR"
./mvnw.cmd -o "-Dmaven.repo.local=$SCRIPT_DIR/../m2repo" -q -DskipTests compile exec:java
