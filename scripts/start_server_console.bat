@echo off
chcp 65001 > nul
echo Khoi dong Server RMI voi giao dien Console (khong co GUI)...
cd /d "%~dp0\.."
if not exist bin\com\library\server\ServerMain.class (
    if not exist build\classes\com\library\server\ServerMain.class (
        call scripts\compile.bat /nopause
    )
)
echo [*] Server RMI dang chay tren cong 1099...
echo [*] Nhan CTRL+C de dung server.
java -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar" com.library.server.ServerMain --headless
pause
