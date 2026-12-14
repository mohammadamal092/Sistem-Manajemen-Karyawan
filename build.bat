@echo off
rem Build SIMKA SGP -> simka-sgp.jar (butuh JDK 17+ di PATH)
setlocal enabledelayedexpansion
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out -cp "lib/*" @sources.txt || goto :err
del sources.txt
set CP=
for %%f in (lib\*.jar) do set CP=!CP! %%f
echo Main-Class: com.sgp.simka.App> manifest.txt
echo Class-Path:!CP!>> manifest.txt
jar cfm simka-sgp.jar manifest.txt -C out . || goto :err
del manifest.txt
echo Selesai: simka-sgp.jar  (jalankan: run.bat)
goto :eof
:err
echo BUILD GAGAL
exit /b 1
