@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo Running culture export...
call mvn -q compile exec:java@export-culture
echo Done.
pause
