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
set "apk=%~dp0Ombra-POS-2.0.2-qa-local.apk"
if not exist "%apk%" (
  echo APK belum ada. Jalankan git pull pada branch phase-7-8-continuation.
  goto failed
)
certutil -hashfile "%apk%" SHA256 | findstr /i /c:"b8b2f229f9923314d7a13f5ec5af99d2df2177271cdb4e5e0681c281f52962b3" >nul
if errorlevel 1 (
  echo SHA256 APK tidak sesuai. Instalasi dihentikan.
  goto failed
)
set "device=emulator-5554"
if not "%~1"=="" set "device=%~1"
adb -s "%device%" get-state || goto failed
adb -s "%device%" install -r "%apk%" || goto failed
adb -s "%device%" shell am start -W -n id.ombra.pos.qa.local/id.ombra.pos.MainActivity || goto failed
echo Ombra QA Lokal terpasang. Gunakan data contoh saja.
pause
exit /b 0
:failed
echo Periksa pesan di atas. Jangan hapus aplikasi lama.
echo Jika signature berbeda, cadangkan QA lama dan gunakan instance LDPlayer baru.
pause
exit /b 1
