@echo off
cd /d "%~dp0"
if not exist out\marinefish\Main.class (
    echo Not compiled yet. Please run build.bat first.
    pause
    exit /b 1
)
echo Starting local mode...
java -cp out marinefish.Main
pause
