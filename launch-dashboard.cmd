@echo off
setlocal
cd /d "%~dp0"

echo [GitSec] 4317 portundaki eski dashboard sureci kontrol ediliyor...
for /f "tokens=5" %%P in ('netstat -ano ^| findstr ":4317" ^| findstr "LISTENING"') do (
  echo [GitSec] Eski dashboard sureci kapatiliyor: PID %%P
  taskkill /PID %%P /T /F >nul 2>&1
)
ping 127.0.0.1 -n 2 >nul

set "GITSEC_PORT_BUSY="
for /f "tokens=5" %%P in ('netstat -ano ^| findstr ":4317" ^| findstr "LISTENING"') do set "GITSEC_PORT_BUSY=%%P"
if defined GITSEC_PORT_BUSY (
  echo [GitSec] HATA: 4317 portundaki PID %GITSEC_PORT_BUSY% kapatilamadi.
  echo [GitSec] Eski dashboard terminalini yonetici yetkisiyle kapatip bu dosyayi yeniden calistirin.
  exit /b 1
)

echo [GitSec] Guncel dashboard derleniyor ve baslatiliyor...
call mvnw.cmd -o "-Dmaven.repo.local=%~dp0..\m2repo" -q -DskipTests compile exec:java
endlocal
