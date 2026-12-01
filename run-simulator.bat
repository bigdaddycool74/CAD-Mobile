@echo off
cd /d "%~dp0mobile-cad-kmp"
call gradlew.bat :composeApp:run
if errorlevel 1 pause