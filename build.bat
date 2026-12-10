@echo off
REM Builds GarageFlow into target\garageflow.jar (a self-contained JAR with all libraries inside).
REM Usage: build.bat              build without running tests (fast)
REM        build.bat tests        build and run the tests too
setlocal EnableExtensions
cd /d "%~dp0"
call "%~dp0tools\check-java.cmd" jdk || goto :failed

set "TESTFLAG=-DskipTests"
if /i "%~1"=="tests" set "TESTFLAG="

echo Building GarageFlow (the first build downloads Maven and libraries - this can take a few minutes)...
call "%~dp0mvnw.cmd" -B -ntp %TESTFLAG% clean package
if errorlevel 1 (
    echo.
    echo [ERROR] The build failed. Read the messages above - the lines starting with ERROR give the reason.
    goto :failed
)
if not exist "target\garageflow.jar" (
    echo [ERROR] The build finished but target\garageflow.jar was not created.
    goto :failed
)
echo.
echo Build OK: target\garageflow.jar
echo Start the application with run.bat
endlocal
call "%~dp0tools\pause.cmd"
exit /b 0

:failed
endlocal
call "%~dp0tools\pause.cmd"
exit /b 1
