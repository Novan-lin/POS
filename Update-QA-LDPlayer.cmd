@echo off
setlocal
pushd "%~dp0" || exit /b 1
where git >nul 2>nul
if errorlevel 1 (
  echo Git belum tersedia di PATH Windows.
  goto failed
)
set "branch="
for /f "delims=" %%b in ('git branch --show-current') do set "branch=%%b"
if not "%branch%"=="phase-7-8-continuation" (
  echo Buka branch phase-7-8-continuation terlebih dahulu. Main tidak akan diubah.
  goto failed
)
git pull --ff-only origin phase-7-8-continuation || goto failed
call "%~dp0releases\Install-QA.cmd" "%~1"
set "rc=%errorlevel%"
popd
exit /b %rc%
:failed
echo Update QA dihentikan. Periksa pesan di atas. Jangan hapus aplikasi lama.
popd
pause
exit /b 1
