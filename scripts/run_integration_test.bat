@echo off
chcp 65001 > nul
echo =========================================================================
echo   CHAY KIEM THU TICH HOP TOAN BO (FULL INTEGRATION TEST)
echo =========================================================================

cd /d "%~dp0\.."

if not exist bin\com\library\test\IntegrationTest.class (
    if not exist build\classes\com\library\test\IntegrationTest.class (
        echo [*] Dang bien dich du an...
        call scripts\compile.bat /nopause
    )
)

echo [*] Dang chay kiem thu toan bo chuc nang...
java -cp "bin;build\classes;dist\DoAnLapTrinhMang.jar" com.library.test.IntegrationTest
pause
