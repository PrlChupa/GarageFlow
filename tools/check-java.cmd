@echo off
REM Internal helper. Usage: call tools\check-java.cmd [jdk]
REM Verifies that Java 21+ is installed ("jdk" also requires the compiler, javac).
REM Exit code 0 = OK, 1 = problem (a clear message has already been printed).
setlocal EnableExtensions
set "NEED_JDK=%~1"

where java >nul 2>nul
if errorlevel 1 goto :nojava

set "JV="
set "JMN="
set "JVFILE=%TEMP%\garageflow-java-version.txt"
java -version >"%JVFILE%" 2>&1
REM The line looks like:  openjdk version "21.0.3" 2024-04-16   (other lines, e.g. "Picked up ...", are skipped)
for /f "usebackq tokens=1,2,3" %%a in ("%JVFILE%") do if /i "%%b"=="version" if not defined JV set "JV=%%~c"
del /q "%JVFILE%" >nul 2>nul
if not defined JV goto :unknown
for /f "tokens=1 delims=.-+_" %%m in ("%JV%") do set /a JMN=%%m 2>nul
if not defined JMN goto :unknown
if %JMN% LSS 21 goto :tooold

if /i "%NEED_JDK%"=="jdk" (
    where javac >nul 2>nul
    if errorlevel 1 goto :nojdk
)
endlocal & exit /b 0

:nojava
echo.
echo [ERROR] Java was not found.
echo         Install Java 21 or newer, then close this window and try again:
echo           - Easiest: open Windows Terminal / PowerShell and run
echo               winget install EclipseAdoptium.Temurin.21.JDK
echo           - Or download "Temurin 21 (LTS)" JDK from https://adoptium.net and tick
echo             "Set JAVA_HOME" and "Add to PATH" in the installer.
endlocal & exit /b 1

:unknown
echo.
echo [ERROR] Could not determine the Java version. Run "java -version" to see what is installed.
endlocal & exit /b 1

:tooold
echo.
echo [ERROR] Java %JV% is installed, but GarageFlow needs Java 21 or newer.
echo         Install Temurin 21 (winget install EclipseAdoptium.Temurin.21.JDK), then open a NEW window and try again.
endlocal & exit /b 1

:nojdk
echo.
echo [ERROR] Java %JV% runs programs, but the JDK compiler (javac) is missing - you have a JRE only.
echo         Building needs the JDK: winget install EclipseAdoptium.Temurin.21.JDK
echo         Then open a NEW window and try again.
endlocal & exit /b 1
