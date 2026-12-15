@echo off
cd /d "%~dp0"
if not exist out\marinefish\Main.class call build.bat
java -cp out marinefish.dev.LogicSelfTest
java -cp out marinefish.dev.ResponseParseSelfTest
java -cp out marinefish.dev.ExtStoreSelfTest
java -cp out marinefish.dev.IntegrationTest
java -cp out marinefish.dev.RestartRecoveryTest
echo.
echo All tests finished.
pause
