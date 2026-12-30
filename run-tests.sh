#!/usr/bin/env bash
# Aura GX6 tests: JVM pure-logic tests (layout, folders, search,
# categories, backup JSON, updater). GeniusX6 (Adhip Pandey), MIT.
set -euo pipefail
cd "$(dirname "$0")"
TOOLCHAINS="$(cd .. && pwd)/.toolchains"
: "${JAVA_HOME:=$TOOLCHAINS/jdk-17.0.21.1+2}"
: "${KOTLINC:=$TOOLCHAINS/kotlinc/bin/kotlinc}"
export JAVA_HOME
PATH="$JAVA_HOME/bin:$PATH"; export PATH
SRC=app/src/main/java/com/geniusx6/gx6launcher
mkdir -p tests/build
"$KOTLINC" "$SRC/Core.kt" "$SRC/UpdateLogic.kt" tests/TestMain.kt \
  -include-runtime -d tests/build/tests.jar
java -jar tests/build/tests.jar
