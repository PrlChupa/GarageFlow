@echo off
REM Internal helper: keeps the window open only when the .bat was started by double-click,
REM so the user can read the result. Does nothing in a terminal or when GARAGEFLOW_NO_PAUSE is set.
if defined GARAGEFLOW_NO_PAUSE exit /b 0
echo %cmdcmdline% | find /i "/c" >nul && pause
exit /b 0
