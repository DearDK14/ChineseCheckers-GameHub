#!/usr/bin/env bash
# Compiles and runs the automated test suite only (no jar packaging).
# Usage: ./test.sh
set -euo pipefail

cd "$(dirname "$0")"

rm -rf out
mkdir -p out

find server network model client tests -name "*.java" > out/sources.txt
javac -d out @out/sources.txt

java -cp out tests.AllTests
