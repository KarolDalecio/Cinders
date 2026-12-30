@echo off
setlocal
cd /d "%~dp0"
java -jar "Cinders.jar" %*
if errorlevel 1 (
  echo.
  echo Confira se o Java 17 ou mais recente esta instalado e disponivel no PATH.
  pause
  exit /b 1
)
