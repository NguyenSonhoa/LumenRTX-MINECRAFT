@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
python -I -B -X utf8 nemotron.py --window
if errorlevel 1 pause
endlocal
