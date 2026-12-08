@echo off
setlocal
cd /d "%~dp0"
if exist ".venv\Scripts\python.exe" (
    ".venv\Scripts\python.exe" bootstrap.py %*
    goto :finish
)
where py >nul 2>nul
if not errorlevel 1 (
    py -3 bootstrap.py %*
    goto :finish
)
rem Si Python no está instalado por separado, buscar el runtime de Codex disponible en este equipo.
for /f "delims=" %%P in ('powershell.exe -NoProfile -Command "(Get-AppxPackage -Name OpenAI.CodexPrimaryRuntime* | Sort-Object Version -Descending | Select-Object -First 1).InstallLocation"') do set "ALEY_RUNTIME=%%P"
if defined ALEY_RUNTIME if exist "%ALEY_RUNTIME%\dependencies\python\python.exe" (
    "%ALEY_RUNTIME%\dependencies\python\python.exe" bootstrap.py %*
    goto :finish
)
where python >nul 2>nul
if not errorlevel 1 (
    python bootstrap.py %*
    goto :finish
)
echo Instala Python 3.10 o posterior y vuelve a ejecutar este archivo.
:finish
pause
