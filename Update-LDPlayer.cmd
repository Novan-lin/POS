@echo off
setlocal
cd /d "%~dp0"
where adb >nul 2>nul || goto failed
where git >nul 2>nul || goto failed
git branch --show-current | findstr /x main >nul || goto failed
git pull --ff-only origin main || goto failed
adb -s emulator-5554 get-state || goto failed
set "apk="
set /p apk=<releases\current.txt
if not exist "releases\%apk%" goto failed
adb -s emulator-5554 install -r "releases\%apk%" || goto failed
adb -s emulator-5554 shell am start -n id.ombra.pos/.MainActivity || goto failed
echo Ombra berhasil diperbarui.
pause
exit /b 0
:failed
echo Update gagal. Periksa branch main, Git, ADB dan LDPlayer emulator-5554. Jangan hapus aplikasi.
pause
exit /b 1
