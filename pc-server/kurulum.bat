@echo off
title PC Kontrol Paneli - Kurulum
cd /d "%~dp0"
echo ============================================
echo   PC Kontrol Paneli - Kurulum
echo ============================================
echo.
echo [1/3] Python paketleri yukleniyor...
python -m pip install -r requirements.txt
echo.
echo [2/3] FPS olcumu icin dxcam deneniyor (opsiyonel)...
python -m pip install dxcam >nul 2>&1
echo.
echo [3/3] Windows acilisinda baslatma ekleniyor...
powershell -NoProfile -Command ^
 "$lnk=Join-Path ([Environment]::GetFolderPath('Startup')) 'PC Kontrol Paneli.lnk';" ^
 "$s=(New-Object -ComObject WScript.Shell).CreateShortcut($lnk);" ^
 "$s.TargetPath='%~dp0start_admin.bat';" ^
 "$s.WorkingDirectory='%~dp0';" ^
 "$s.WindowStyle=7;" ^
 "$s.Save()"
if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" (
  echo [OK] adb bulundu - USB otomatik eslesme hazir.
) else (
  where adb >nul 2>nul
  if errorlevel 1 (
    echo [!] adb bulunamadi.
    echo     USB ile otomatik eslesme icin platform-tools indirin:
    echo     https://developer.android.com/tools/releases/platform-tools
    echo     Indirip klasoru C:\platform-tools yapin.
  )
)
echo.
echo Kurulum tamamlandi. Sunucuyu baslatmak icin start_admin.bat dosyasini calistirin.
pause
