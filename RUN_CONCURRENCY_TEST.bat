@echo off
chcp 65001 > nul
title KIỂM THỬ TRANH CHẤP - CONCURRENCY TEST
cd /d "%~dp0"
java -Dfile.encoding=UTF-8 -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar" com.library.test.ConcurrencyTest
pause
