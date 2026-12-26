@echo off
title Health Data Management and Informatics System - Server
echo ===================================================================
echo  Health Data Management and Informatics System
echo  Spring Boot 3.3.5 Server Starter
echo ===================================================================
echo.
cd /d "%~dp0"

echo Compiling and starting Spring Boot server...
echo URL: http://localhost:8080/
echo.
call mvnw.cmd spring-boot:run
pause
