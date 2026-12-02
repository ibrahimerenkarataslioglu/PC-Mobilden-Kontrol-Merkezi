@echo off
title PC Kontrol Paneli - Sunucu (Yonetici)
cd /d "%~dp0"
powershell -NoProfile -Command "Start-Process -FilePath 'python' -ArgumentList '-m','kpnl' -Verb RunAs -WorkingDirectory '%~dp0'"
