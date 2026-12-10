@echo off
REM ====================================================================
REM  Maven Wrapper for GarageFlow (Windows).
REM  Runs Apache Maven without requiring a Maven installation:
REM    1. uses the copy in .mvn\maven-<version> if it already exists;
REM    2. otherwise downloads the official Maven zip from Maven Central,
REM       verifies its SHA-512 checksum and unpacks it into .mvn\ ;
REM    3. as a last resort uses "mvn" from PATH (if the download failed).
REM  Usage:  mvnw.cmd <any Maven arguments>     e.g.  mvnw.cmd clean package
REM  Needs: JDK 21+ (java and javac) and, for the first run, internet access.
REM ====================================================================
setlocal EnableExtensions
set "ROOT=%~dp0"
set "MAVEN_VERSION=3.9.11"
set "MAVEN_HOME_DIR=%ROOT%.mvn\maven-%MAVEN_VERSION%"
set "MAVEN_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip"
set "MAVEN_ZIP=%ROOT%.mvn\apache-maven-%MAVEN_VERSION%-bin.zip"
set "MAVEN_TMP=%ROOT%.mvn\unpack"

if exist "%MAVEN_HOME_DIR%\bin\mvn.cmd" goto :run

echo [mvnw] Maven %MAVEN_VERSION% is not installed locally. Downloading it once (about 9 MB)...
if not exist "%ROOT%.mvn" mkdir "%ROOT%.mvn"
where powershell >nul 2>nul
if errorlevel 1 goto :fallback

REM Download the zip and its published SHA-512, compare them, unpack. All in one PowerShell call.
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$ErrorActionPreference='Stop'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; $ProgressPreference='SilentlyContinue';" ^
  "$zip='%MAVEN_ZIP%'; $tmp='%MAVEN_TMP%';" ^
  "Invoke-WebRequest -UseBasicParsing -Uri '%MAVEN_URL%' -OutFile $zip;" ^
  "$expected=((New-Object Net.WebClient).DownloadString('%MAVEN_URL%.sha512').Trim() -split '\s+')[0].ToLower();" ^
  "$actual=(Get-FileHash -Algorithm SHA512 -Path $zip).Hash.ToLower();" ^
  "if ($expected -ne $actual) { throw 'Checksum mismatch: the downloaded Maven archive is corrupt or was tampered with.' };" ^
  "if (Test-Path $tmp) { Remove-Item -Recurse -Force $tmp };" ^
  "Expand-Archive -Path $zip -DestinationPath $tmp -Force;" ^
  "Move-Item -Path (Join-Path $tmp 'apache-maven-%MAVEN_VERSION%') -Destination '%MAVEN_HOME_DIR%';" ^
  "Remove-Item -Recurse -Force $tmp; Remove-Item -Force $zip"
if errorlevel 1 (
    echo [mvnw] Could not download or unpack Maven. Details are shown above.
    goto :fallback
)
if not exist "%MAVEN_HOME_DIR%\bin\mvn.cmd" goto :fallback
echo [mvnw] Maven %MAVEN_VERSION% is ready.

:run
call "%MAVEN_HOME_DIR%\bin\mvn.cmd" %*
set "RC=%ERRORLEVEL%"
endlocal & exit /b %RC%

:fallback
where mvn >nul 2>nul
if errorlevel 1 (
    echo [mvnw] ERROR: Maven could not be downloaded and "mvn" is not on your PATH.
    echo        Check your internet connection / proxy / firewall (the file comes from repo.maven.apache.org^),
    echo        then run this again. Or download Maven manually from https://maven.apache.org/download.cgi
    echo        and unpack it so that this file exists: .mvn\maven-%MAVEN_VERSION%\bin\mvn.cmd
    endlocal & exit /b 1
)
echo [mvnw] Using Maven found on PATH instead.
call mvn %*
set "RC=%ERRORLEVEL%"
endlocal & exit /b %RC%
