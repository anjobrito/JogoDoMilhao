@echo off
setlocal
cd /d "%~dp0"
echo Corrigindo o caminho do JDK 8 FX do NetBeans...
powershell.exe -NoProfile -STA -ExecutionPolicy Bypass -File "%~dp0Configurar-JDK8-NetBeans.ps1"
set "RESULT=%ERRORLEVEL%"
echo.
if not "%RESULT%"=="0" echo Configuracao nao concluida. Veja o erro acima.
pause
exit /b %RESULT%
