#!/usr/bin/env bash
cd "$(dirname "$0")"
[ -f simka-sgp.jar ] || ./build.sh
java -jar simka-sgp.jar
