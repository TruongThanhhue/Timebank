@echo off
setlocal
pushd "%~dp0"
title TimeBank - F04 Smart Scheduling
powershell.exe -NoProfile -File ".\build.ps1"
if errorlevel 1 goto fail
powershell.exe -NoProfile -File ".\tools\identity.ps1" -Demo
if errorlevel 1 goto fail
popd
exit /b 0
:fail
echo Check JDK 21, Maven 3.9 and PostgreSQL 17.
popd
pause
exit /b 1
