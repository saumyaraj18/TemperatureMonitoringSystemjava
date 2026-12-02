#!/bin/sh
# Linux / Mac: chmod +x run.sh && ./run.sh
mkdir -p bin
javac -encoding UTF-8 -d bin src/tempmonitor/*.java && java -cp bin tempmonitor.Main
