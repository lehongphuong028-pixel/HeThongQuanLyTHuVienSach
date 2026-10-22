@echo off
chcp 65001 > nul
echo ===================================================
echo   KHỞI ĐỘNG CLIENT QUẢN LÝ THƯ VIỆN (SWING GUI)
echo ===================================================

cd /d "%~dp0\.."

if not exist bin\com\library\client\ClientMain.class (
    if not exist build\classes\com\library\client\ClientMain.class (
        echo [*] Du an chua duoc bien dich. Tien hanh bien dich tu dong...
        call scripts\compile.bat
    )
)

echo [*] Đang khởi chạy Giao diện Client đồ họa...
start java -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar" com.library.client.ClientMain

