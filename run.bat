@echo off
cd /d "%~dp0"
if not exist simka-sgp.jar call build.bat
java -jar simka-sgp.jar
