@echo off
setlocal
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\build.ps1 -Offline
if errorlevel 1 goto failed
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\tools\identity.ps1 -DemoF15 -Offline -Port 8091
if not errorlevel 1 exit /b 0
:failed
echo F15 demo failed. See docs\notifications.md
pause
exit /b 1
