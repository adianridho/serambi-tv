@echo off
chcp 65001 >nul
title Serambi TV
cd /d "%~dp0"
if not exist "%~dp0berkas\pasang-otomatis.ps1" (
  echo Ekstrak dulu ZIP ini: klik kanan, Extract All. Lalu buka file ini dari folder hasilnya.
  pause
  exit /b 1
)
echo.
echo   SERAMBI TV
echo   ==========
echo     1. Pasang Serambi TV
echo     2. Atur aplikasi bawaan TV (matikan atau hidupkan lagi)
echo     3. Kembalikan TV seperti semula
echo     4. Keluar
echo.
choice /c 1234 /n /m "Ketik angka pilihan Anda: "
if errorlevel 4 exit /b
if errorlevel 3 goto kembali
if errorlevel 2 goto aplikasi
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0berkas\pasang-otomatis.ps1" -Aksi pasang
goto akhir
:aplikasi
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0berkas\pasang-otomatis.ps1" -Aksi aplikasi
goto akhir
:kembali
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0berkas\pasang-otomatis.ps1" -Aksi kembali
:akhir
echo.
pause
