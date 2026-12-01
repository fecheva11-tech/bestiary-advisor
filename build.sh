#!/usr/bin/env bash
# Builds the mod and copies the finished jar to ./dist/ (the file players drop in their mods folder).
# Needs Java 25 and Gradle 9.4+ on your PATH.
set -euo pipefail

gradle build
mkdir -p dist
cp build/libs/bestiary-advisor-*.jar dist/
rm -f dist/*-sources.jar
echo "Done. Mod jar:"
ls dist/
