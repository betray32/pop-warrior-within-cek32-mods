@echo off
rem Double-click to install or update the launcher. Options: see install.ps1.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0install.ps1" %*
echo.
pause
