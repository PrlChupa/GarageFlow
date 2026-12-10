@echo off
REM Starts only the GarageFlow web server (no window): customer order tracking + staff dashboard.
REM Optional: set GARAGEFLOW_PORT=8080 and GARAGEFLOW_PASSWORD=your-password before running.
setlocal EnableExtensions
cd /d "%~dp0"
call "%~dp0tools\check-java.cmd" || goto :failed
if not exist "target\garageflow.jar" (
    set "GARAGEFLOW_NO_PAUSE=1"
    call "%~dp0build.bat"
    if errorlevel 1 goto :failed
)
java -jar "%~dp0target\garageflow.jar" --server
endlocal
exit /b 0

:failed
endlocal
call "%~dp0tools\pause.cmd"
exit /b 1
