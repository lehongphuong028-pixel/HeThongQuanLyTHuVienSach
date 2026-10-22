@echo off
chcp 65001 > nul
cd /d "%~dp0"
start "CLIENT THU VIEN" cmd /c "chcp 65001 > nul && cd /d "%~dp0" && java -Dfile.encoding=UTF-8 -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar" com.library.client.ClientMain"
