#!/usr/bin/env bash
# Build SIMKA SGP -> simka-sgp.jar (butuh JDK 17+). Semua jar di lib/ otomatis ikut (termasuk FlatLaf bila ada).
set -e
cd "$(dirname "$0")"
rm -rf out && mkdir out
javac -encoding UTF-8 -d out -cp "lib/*" $(find src -name '*.java')
CP=$(ls lib/*.jar | tr '\n' ' ')
printf "Main-Class: com.sgp.simka.App\nClass-Path: %s\n" "$CP" > manifest.txt
jar cfm simka-sgp.jar manifest.txt -C out .
rm -f manifest.txt
echo "Selesai: simka-sgp.jar  (jalankan: ./run.sh)"
