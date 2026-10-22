@echo off
chcp 65001 > nul
title CLIENT - QUẢN LÝ THƯ VIỆN
cd /d "%~dp0"
java -Dfile.encoding=UTF-8 -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar" com.library.client.ClientMain
if %ERRORLEVEL% NEQ 0 pause
