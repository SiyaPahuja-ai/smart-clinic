#!/bin/sh
# Runs the app from ./out (no Maven) with every jar in lib/ on the classpath.
exec java -cp "out:lib/*" clinic.Main "$@"
