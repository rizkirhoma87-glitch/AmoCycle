@echo off
title AmoCycle Dev Launcher
cd /d "%~dp0"

echo [1/3] Memeriksa MySQL Laragon (port 3306)...
netstat -ano | findstr ":3306 " | findstr "LISTENING" >nul
if errorlevel 1 (
    echo Menjalankan MySQL Laragon...
    start "AmoCycle MySQL" /min "C:\laragon\bin\mysql\mysql-8.0.30-winx64\bin\mysqld.exe" --defaults-file="C:\laragon\bin\mysql\mysql-8.0.30-winx64\my.ini"
    timeout /t 3 >nul
)

echo [2/3] Memeriksa Apache Laragon (port 80)...
netstat -ano | findstr ":80 " | findstr "LISTENING" >nul
if errorlevel 1 (
    echo Menjalankan Apache Laragon...
    start "AmoCycle Apache" /min "C:\laragon\bin\apache\httpd-2.4.54-win64-VS16\bin\httpd.exe" -d "C:/laragon/bin/apache/httpd-2.4.54-win64-VS16"
)

echo.
echo Web Admin : http://localhost/AmoCycle/backend/public/login
echo API Emul  : http://10.0.2.2/AmoCycle/backend/public/api/
for /f "tokens=2 delims=:" %%a in ('ipconfig ^| findstr /C:"IPv4 Address"') do (
    for /f "tokens=* delims= " %%b in ("%%a") do echo API Wi-Fi : http://%%b/AmoCycle/backend/public/api/
)
echo.
echo [3/3] Menjalankan Simulator Sensor setiap 5 detik (php artisan schedule:work)...
php artisan schedule:work
