@echo off
setlocal
title TimeBank - Tro ly AI
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0tools\assistant.ps1"
pause
