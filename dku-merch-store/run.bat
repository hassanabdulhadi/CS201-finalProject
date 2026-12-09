@echo off
rem Compiles the Java backend and starts the store at http://localhost:8080
rem Usage:  run.bat          (port 8080)
rem         run.bat 9090     (another port)
cd /d "%~dp0"

echo Compiling Java backend...
if exist out rmdir /s /q out
javac -encoding UTF-8 -d out -sourcepath backend\src backend\src\Main.java
if errorlevel 1 (
    echo.
    echo Compile failed. Make sure a JDK 17 or newer is installed: javac -version
    pause
    exit /b 1
)

java -cp out Main %*
