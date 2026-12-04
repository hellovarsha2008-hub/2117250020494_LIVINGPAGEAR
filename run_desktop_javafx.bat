@echo off
echo =========================================================================
echo    LIVING PAGE AR - Interactive 3D Anatomy Learning (JavaFX Edition)
echo    100%% Pure Java Application (OpenJDK 25 + OpenJFX)
echo =========================================================================
echo.

if not exist bin mkdir bin

echo Compiling JavaFX application...
javac --module-path javafx-lib --add-modules javafx.controls,javafx.graphics -d bin desktop\LivingPageFX.java
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Compilation failed.
    pause
    exit /b %ERRORLEVEL%
)

echo Starting Living Page AR (JavaFX Edition)...
java --module-path javafx-lib --add-modules javafx.controls,javafx.graphics -cp bin desktop.LivingPageFX
pause
