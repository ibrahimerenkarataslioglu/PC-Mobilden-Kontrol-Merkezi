@echo off
title PC Kontrol Paneli - Sunucu
cd /d "%~dp0"
echo Sunucu baslatiliyor... (yeni pencere kapatabilirsiniz, arka planda calisir)
if exist "%LOCALAPPDATA%\Programs\Python\Python*\python.exe" (
  for /f "delims=" %%P in ('dir /b /s "%LOCALAPPDATA%\Programs\Python\Python*\python.exe" 2^>nul') do set PY=%%P
)
if not defined PY set PY=python
start "" %PY% -m kpnl
