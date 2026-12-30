@echo off
setlocal
where adb >nul 2>nul
if errorlevel 1 (
  echo ADB belum tersedia di PATH Windows.
  goto failed
)
if not exist "%~dp0Ombra-POS-1.4.0-qa.apk" (
  echo Ekstrak APK dan skrip ke folder yang sama dahulu.
  goto failed
)
set "device=emulator-5554"
adb -s %device% get-state || goto failed
adb -s %device% install -r "%~dp0Ombra-POS-1.4.0-qa.apk" || goto failed
adb -s %device% shell am start -W -n id.ombra.pos.qa/id.ombra.pos.MainActivity || goto failed
echo Ombra POS QA terpasang. Gunakan data contoh saja.
pause
exit /b 0
:failed
echo Periksa pesan di atas. Jangan hapus aplikasi lama.
pause
exit /b 1
