@REM ----------------------------------------------------------------------------
@REM Maven Wrapper Script for Windows
@REM ----------------------------------------------------------------------------
@IF "%DEBUG%" == "" @ECHO OFF
@SETLOCAL EnableDelayedExpansion enableextensions

SET "DIR=%~dp0"
IF "%DIR%" == "" SET "DIR=."

@REM If Apache NetBeans or system Maven is installed, use it as fallback
WHERE mvn >nul 2>nul
IF %ERRORLEVEL% EQU 0 (
    mvn %*
    EXIT /B %ERRORLEVEL%
)

IF EXIST "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd" (
    "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd" %*
    EXIT /B %ERRORLEVEL%
)

ECHO Error: Apache Maven not found on PATH or Maven Wrapper. Please install Maven or add it to PATH.
EXIT /B 1

