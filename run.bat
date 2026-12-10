@echo off
REM Starts GarageFlow. Double-click this file.
REM It builds the application automatically the first time (or when "rebuild" is given).
REM Usage: run.bat             start (build first if needed)
REM        run.bat rebuild     force a fresh build, then start
setlocal EnableExtensions
cd /d "%~dp0"
call "%~dp0tools\check-java.cmd" || goto :failed

if /i "%~1"=="rebuild" if exist "target\garageflow.jar" del /q "target\garageflow.jar"

if not exist "target\garageflow.jar" (
    echo First start: building GarageFlow. This happens only once.
    call "%~dp0tools\check-java.cmd" jdk || goto :failed
    set "GARAGEFLOW_NO_PAUSE=1"
    call "%~dp0build.bat"
    if errorlevel 1 goto :failed
)
if not exist "target\garageflow.jar" (
    echo [ERROR] target\garageflow.jar is missing even after the build.
    goto :failed
)

echo Starting GarageFlow...
start "GarageFlow" javaw -jar "%~dp0target\garageflow.jar"
endlocal
exit /b 0

:failed
endlocal
call "%~dp0tools\pause.cmd"
exit /b 1
