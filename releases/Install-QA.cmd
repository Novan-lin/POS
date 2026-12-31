@echo off
setlocal
where adb >nul 2>nul
if errorlevel 1 (
  echo ADB belum tersedia di PATH Windows.
  goto failed
)
where certutil >nul 2>nul
if errorlevel 1 (
  echo Pemeriksaan SHA256 tidak tersedia. Instalasi dihentikan.
  goto failed
)
set "apk=%~dp0Ombra-POS-2.0.0-qa.apk"
if not exist "%apk%" (
  echo APK belum ada. Jalankan git pull pada branch phase-7-8-continuation.
  goto failed
)
certutil -hashfile "%apk%" SHA256 | findstr /i /c:"cc4c5c75167130c481c9c4be4e527d7835fb86f69265863514b15b4945ca3c0d" >nul
if errorlevel 1 (
  echo SHA256 APK tidak sesuai. Instalasi dihentikan.
  goto failed
)
set "device=emulator-5554"
if not "%~1"=="" set "device=%~1"
adb -s "%device%" get-state || goto failed
adb -s "%device%" install -r "%apk%" || goto failed
adb -s "%device%" shell am start -W -n id.ombra.pos.qa/id.ombra.pos.MainActivity || goto failed
echo Ombra POS QA terpasang. Gunakan data contoh saja.
pause
exit /b 0
:failed
echo Periksa pesan di atas. Jangan hapus aplikasi lama.
echo Jika signature berbeda, cadangkan QA lama dan gunakan instance LDPlayer baru.
pause
exit /b 1
