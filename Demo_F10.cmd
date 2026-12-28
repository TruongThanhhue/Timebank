@echo off
setlocal
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\build.ps1 -Offline
if errorlevel 1 goto failed
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\tools\identity.ps1 -DemoF10 -Offline -Port 8090
if not errorlevel 1 exit /b 0
:failed
echo F10 demo failed. See docs\assistant.md
pause
exit /b 1
