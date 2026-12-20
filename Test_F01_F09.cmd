@echo off
setlocal
title TimeBank - Tests F01 F09
powershell.exe -NoProfile -File "%~dp0tools\identity.ps1"
if errorlevel 1 pause
