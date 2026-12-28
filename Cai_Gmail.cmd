@echo off
setlocal
title TimeBank - Gmail
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0tools\gmail.ps1"
pause
