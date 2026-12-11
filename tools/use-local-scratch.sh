#!/usr/bin/env bash
# Builds Scratch for Java from a local checkout and installs its fat jar as
# local.scratch4j:scratch-all:dev, which painter-game depends on.
# Never touches the real org.openpatch artifacts in ~/.m2.
set -euo pipefail
LIB="${SCRATCH4J_DIR:-$HOME/Sources/openpatch/scratch-for-java}"
(cd "$LIB" && mvn -q package -pl all -am -DskipTests)
JAR=$(ls -t "$LIB"/all/target/scratch-*-all.jar | grep -v nrw | head -1)
mvn -q install:install-file -Dfile="$JAR" -DgroupId=local.scratch4j -DartifactId=scratch-all \
  -Dversion=dev -Dpackaging=jar -DgeneratePom=true
echo "Installed $JAR as local.scratch4j:scratch-all:dev"
