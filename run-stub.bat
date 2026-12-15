@echo off
cd /d "%~dp0"
if not exist out\marinefish\stub\StubServer.class (
    echo Not compiled yet. Please run build.bat first.
    pause
    exit /b 1
)
echo Starting stub server on port 63042...
java -cp out marinefish.stub.StubServer 63042 ./server-data
pause
