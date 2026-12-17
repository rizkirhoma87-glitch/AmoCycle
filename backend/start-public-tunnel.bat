@echo off
title AmoCycle Public Tunnel (Beda Wi-Fi / Data Seluler)
cd /d "%~dp0"

echo [1/4] Memastikan MySQL aktif...
netstat -ano | findstr ":3306 " | findstr "LISTENING" >nul
if errorlevel 1 (
    start "AmoCycle MySQL" /min "C:\laragon\bin\mysql\mysql-8.0.30-winx64\bin\mysqld.exe" --defaults-file="C:\laragon\bin\mysql\mysql-8.0.30-winx64\my.ini"
    timeout /t 3 >nul
)

echo [2/4] Memastikan Laravel API aktif di port 8000...
netstat -ano | findstr ":8000 " | findstr "LISTENING" >nul
if errorlevel 1 (
    start "AmoCycle API 8000" cmd /k php artisan serve --host=127.0.0.1 --port=8000
    timeout /t 2 >nul
)

echo [3/4] Menjalankan Simulator Sensor (schedule:work)...
start "AmoCycle Simulator" /min cmd /k php artisan schedule:work

echo [4/4] Membuka Cloudflare Public Tunnel...
echo Salin URL https://xxxx.trycloudflare.com yang muncul di bawah,
echo lalu masukkan ke menu "Pengaturan Server API" / "Ubah Server" di HP Anda.
echo.
"C:\Program Files (x86)\cloudflared\cloudflared.exe" tunnel --url http://127.0.0.1:8000
pause
