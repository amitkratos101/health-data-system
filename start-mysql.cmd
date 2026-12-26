@echo off
title Health Data Management System - MySQL Server
setlocal
if "%~1"=="" (
    echo Usage: start-mysql.cmd ^<MYSQL_PASSWORD^> [GEMINI_API_KEY]
    echo Example: start-mysql.cmd mypassword
    exit /b 1
)
cd /d "%~dp0"
if not exist "target\health-data-system-1.0.0.jar" (
    echo Executable JAR not found. Building with mvnw.cmd package -DskipTests ...
    call mvnw.cmd package -DskipTests || exit /b 1
)
set MYSQL_USERNAME=%MYSQL_USERNAME:-root%
set MYSQL_PASSWORD=%~1
if not "%~2"=="" set GEMINI_API_KEY=%~2
echo Starting on http://localhost:8080 with MySQL profile...
java -jar "target\health-data-system-1.0.0.jar"
