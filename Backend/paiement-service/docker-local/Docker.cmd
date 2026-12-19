@echo off
powershell.exe -NoProfile -File "%~dp0Switch.ps1" Docker
if errorlevel 1 pause
