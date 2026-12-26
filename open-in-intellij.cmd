@echo off
title Opening Health Informatics System in IntelliJ IDEA...
echo ===================================================================
echo  Opening Health Data Management and Informatics System in IntelliJ
echo ===================================================================
echo Project Location: %~dp0
echo.

if exist "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.2\bin\idea64.exe" (
    start "" "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.2\bin\idea64.exe" "%~dp0"
    echo Project opened in IntelliJ IDEA!
    goto end
)

:: Fallback check for any JetBrains idea in PATH or standard Program Files
start "" idea64 "%~dp0" 2>nul
if %errorlevel% neq 0 (
    echo IntelliJ IDEA not found in standard directory.
    echo Please open IntelliJ IDEA manually, click 'File' -^> 'Open', and select this folder:
    echo %~dp0
    pause
)

:end
