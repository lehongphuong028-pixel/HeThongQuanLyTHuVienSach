@echo off
chcp 65001 > nul
echo =========================================================================
echo   CHẠY KIỂM THỬ ĐỒNG THỜI: CHỐNG MƯỢN TRÙNG 1 QUYỂN SÁCH CÙNG LÚC
echo =========================================================================

cd /d "%~dp0\.."

if not exist bin\com\library\test\ConcurrencyTest.class (
    if not exist build\classes\com\library\test\ConcurrencyTest.class (
        echo [*] Đang biên dịch dự án...
        call scripts\compile.bat
    )
)

echo [*] Đang chạy kiểm thử tranh chấp đa luồng (Concurrency Race Condition Test)...
java -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar" com.library.test.ConcurrencyTest
pause

