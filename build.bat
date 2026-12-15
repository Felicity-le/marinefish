@echo off
cd /d "%~dp0"
echo Building project...
if exist out rmdir /s /q out
mkdir out
dir /b /s src\*.java test\*.java > sources.txt
"C:\Program Files\Java\latest\jdk-25\bin\javac.exe" --release 17 -encoding UTF-8 -d out @sources.txt
if errorlevel 1 (
    echo BUILD FAILED. Please install JDK 17 or higher.
    del sources.txt
    pause
    exit /b 1
)
del sources.txt
echo BUILD OK. You can now run run-local.bat
pause
