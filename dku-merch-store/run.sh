#!/usr/bin/env sh
# Compiles the Java backend and starts the store at http://localhost:8080
# Usage:  ./run.sh          (port 8080)
#         ./run.sh 9090     (another port)
set -e
cd "$(dirname "$0")"

echo "Compiling Java backend..."
rm -rf out
javac -encoding UTF-8 -d out -sourcepath backend/src backend/src/Main.java

java -cp out Main "$@"
