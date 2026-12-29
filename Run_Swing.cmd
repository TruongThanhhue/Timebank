@echo off
setlocal
title TimeBank - Swing
powershell.exe -NoProfile -File "%~dp0tools\swing.ps1"
if errorlevel 1 (
    pause
    exit /b 1
)
