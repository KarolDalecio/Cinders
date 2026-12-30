@echo off
setlocal
cd /d "%~dp0"
if not exist "build" mkdir "build"
javac --release 17 -encoding UTF-8 -sourcepath src -d build src\Cinders.java
if errorlevel 1 goto falha
jar --create --file Cinders.jar --main-class Cinders -C build . -C . assets
if errorlevel 1 goto falha
echo Cinders.jar gerado.
exit /b 0
:falha
echo Confira se o JDK 17 ou mais recente esta instalado e disponivel no PATH.
pause
exit /b 1
