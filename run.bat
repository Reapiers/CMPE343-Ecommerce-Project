@echo off
REM ================================================================
REM  HASSMARKT - CMPE 343 Terminal E-Commerce
REM  Double-click this file (or type run.bat in Command Prompt) to
REM  compile the project and start it with full animations.
REM ================================================================
setlocal
cd /d "%~dp0"
chcp 65001 >nul
title HASSMARKT - CMPE 343 E-Commerce

where javac >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Java JDK was not found. Install JDK 17 or newer and add it to PATH.
    pause
    exit /b 1
)

if not exist "lib\*.jar" (
    echo [ERROR] MySQL Connector/J was not found in the lib folder.
    pause
    exit /b 1
)

echo Compiling HASSMARKT...
if exist "out\cli" rmdir /s /q "out\cli"
javac -encoding UTF-8 -cp "lib/*" -d "out\cli" src\*.java
if errorlevel 1 (
    echo [ERROR] Compilation failed. Fix the errors above and try again.
    pause
    exit /b 1
)

REM Read the window width so the application can center itself (falls back to 120 columns).
set "COLS=120"
for /f "delims=" %%W in ('powershell -NoProfile -Command "$Host.UI.RawUI.WindowSize.Width" 2^>nul') do set "COLS=%%W"

java -Dui.animations=true -Dui.columns=%COLS% -cp "out\cli;lib/*" Main

echo.
pause
endlocal
