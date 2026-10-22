@echo off
chcp 65001 > nul
echo ===================================================
echo   KHỞI ĐỘNG SERVER QUẢN LÝ THƯ VIỆN (JAVA RMI)
echo ===================================================

cd /d "%~dp0\.."

if not exist bin\com\library\server\ServerMain.class (
    if not exist build\classes\com\library\server\ServerMain.class (
        echo [*] Du an chua duoc bien dich. Tien hanh bien dich tu dong...
        call scripts\compile.bat
    )
)

echo [*] Đang khởi động Server RMI trên cổng 1099...
java -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar;lib\*" com.library.server.ServerMain
pause
