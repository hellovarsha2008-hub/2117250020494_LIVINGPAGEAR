@echo off
title Living Page AR - Pure Java Application
echo ========================================================
echo   Living Page AR: Interactive 3D Anatomy (100% Java)
echo ========================================================
echo.
if not exist "bin" mkdir bin

echo [1/2] Synchronizing Anatomy Assets (Pure Java)...
javac -d bin desktop\CopyAssets.java
java -cp bin CopyAssets

echo.
echo [2/2] Compiling and Launching 3D Anatomy Viewer (Pure Java)...
javac -d bin desktop\LivingPageDesktop.java
if %errorlevel% neq 0 (
    echo [ERROR] Java compilation failed. Make sure JDK is installed.
    pause
    exit /b %errorlevel%
)

echo.
echo [SUCCESS] Launching Pure Java Desktop Application...
start java -cp bin LivingPageDesktop
exit /b 0
