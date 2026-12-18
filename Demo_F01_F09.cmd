@echo off
setlocal
title TimeBank - F01 F09
powershell.exe -NoProfile -File "%~dp0tools\identity.ps1" -Demo
if errorlevel 1 pause
