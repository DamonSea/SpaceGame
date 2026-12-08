#!/usr/bin/env bash
# Builds Starfire.jar (game code + images + sounds in one file).
# Run it from the repo folder:  ./build.sh
# Then play with:               java -jar build/Starfire.jar
set -euo pipefail
cd "$(dirname "$0")"

rm -rf build
mkdir -p build/classes
javac --release 21 -d build/classes spacegame/*.java
cp -R Images Sounds build/classes/
jar --create --file build/Starfire.jar --main-class spacegame.SpaceGame -C build/classes .
echo "Built build/Starfire.jar"
