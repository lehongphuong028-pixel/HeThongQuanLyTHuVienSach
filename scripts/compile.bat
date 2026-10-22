@echo off
chcp 65001 > nul
echo ===================================================
echo   BIEN DICH DU AN HE THONG QUAN LY THU VIEN RMI
echo ===================================================

cd /d "%~dp0\.."

if exist "C:\Program Files\Java\jdk1.8.0_202\bin" set "PATH=C:\Program Files\Java\jdk1.8.0_202\bin;%PATH%"

if not exist bin mkdir bin
if not exist build\classes mkdir build\classes

echo [*] Dang bien dich ma nguon Java (Tuong thich Java 8 va moi phien ban NetBeans)...
powershell -NoProfile -Command "$utf8NoBom = New-Object System.Text.UTF8Encoding($false); $files = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName.Substring((Get-Location).Path.Length + 1) }; [System.IO.File]::WriteAllLines('sources.txt', $files, $utf8NoBom); javac -encoding UTF-8 -source 1.8 -target 1.8 -cp 'lib/*' -d bin '@sources.txt'; $code = $LASTEXITCODE; if (Test-Path sources.txt) { Remove-Item sources.txt }; exit $code"

if %ERRORLEVEL% EQU 0 (
    powershell -NoProfile -Command "Copy-Item -Path bin\* -Destination build\classes -Recurse -Force -ErrorAction SilentlyContinue"
    echo [OK] Bien dich thanh cong 100 percent! Cac file .class da co trong bin va build\classes.
) else (
    echo [LOI] Co loi xay ra trong qua trinh bien dich.
    if "%1"=="" pause
    exit /b 1
)

echo ===================================================
if "%1"=="" pause
