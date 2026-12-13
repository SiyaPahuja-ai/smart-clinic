#!/bin/sh
# Build WITHOUT Maven: put the jars (flatlaf, sqlite-jdbc and/or mysql-connector-j) into lib/ first (optional).
set -e
rm -rf out && mkdir -p out
CP="$(ls lib/*.jar 2>/dev/null | tr '\n' ':')."
javac -encoding UTF-8 --release 17 -d out -cp "$CP" $(find src/main/java -name '*.java')
cp src/main/resources/*.sql out/
echo "Built into ./out  -  run with ./run.sh"
