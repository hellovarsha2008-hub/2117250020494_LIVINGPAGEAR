@echo off
echo =========================================================================
echo    LIVING PAGE AR - 1-Click Install to Connected Android Phone
echo =========================================================================
echo.

if exist "C:\Users\HI\.jdks\jbr-21.0.11\bin\java.exe" set "JAVA_HOME=C:\Users\HI\.jdks\jbr-21.0.11"
set ADB=C:\Users\HI\AppData\Local\Android\Sdk\platform-tools\adb.exe

echo [1/3] Building Android APK...
call gradlew.bat assembleDebug
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Gradle build failed.
    pause
    exit /b %ERRORLEVEL%
)

echo.
echo [2/3] Installing onto connected phone via ADB...
"%ADB%" install -r app\build\outputs\apk\debug\app-debug.apk
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Installation failed. Ensure your phone is connected with USB Debugging enabled.
    pause
    exit /b %ERRORLEVEL%
)

echo.
echo [3/3] Launching Living Page AR on phone...
"%ADB%" shell am start -n com.livingpage.ar/.MainActivity

echo.
echo [SUCCESS] Living Page AR is now running on your phone!
pause
