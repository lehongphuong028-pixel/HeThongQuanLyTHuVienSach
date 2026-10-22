@echo off
chcp 65001 > nul
title SERVER - QUẢN LÝ THƯ VIỆN RMI
cd /d "%~dp0"
java -Dfile.encoding=UTF-8 -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar;lib\*" com.library.server.ServerMain
if %ERRORLEVEL% NEQ 0 pause
