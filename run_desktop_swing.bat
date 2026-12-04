@echo off
echo =========================================================================
echo    LIVING PAGE AR - Interactive 3D Anatomy Learning (JDK Swing Fallback)
echo    100%% Pure Java Application (Zero external dependencies)
echo =========================================================================
echo.

if not exist bin mkdir bin

echo Compiling Swing desktop application...
javac -d bin desktop\LivingPageDesktop.java
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Compilation failed.
    pause
    exit /b %ERRORLEVEL%
)

echo Starting Living Page AR (Swing Edition)...
java -cp bin LivingPageDesktop
pause
