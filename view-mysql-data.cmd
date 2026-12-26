@echo off
title Health DB - View MySQL Data (read-only)
set MYSQL="C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
if "%~1"=="" (
    set /p PASS=Enter MySQL root password: 
) else (
    set PASS=%~1
)
echo ==========================================================
echo  health_db contents on localhost:3306 (read-only)
echo ==========================================================
%MYSQL% -u root -p%PASS% -t health_db -e "SELECT * FROM users; SELECT * FROM patients; SELECT * FROM appointments; SELECT * FROM health_records; SELECT * FROM ai_report_explanations;"
pause
