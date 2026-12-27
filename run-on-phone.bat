@echo off
setlocal
title Balencio on your phone
cd /d "%~dp0"

if not defined JAVA_HOME set "JAVA_HOME=%USERPROFILE%\.jdks\temurin-17"
if not defined ANDROID_HOME set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"

if not exist "%ADB%" (
  echo Android tools were not found in %ANDROID_HOME%
  goto :failed
)

"%ADB%" start-server >nul 2>&1
"%ADB%" get-state >nul 2>&1
if errorlevel 1 (
  echo Your phone is not ready. This is what the computer can see:
  echo.
  "%ADB%" devices
  echo Nothing listed:  plug in the cable and turn on USB debugging.
  echo "unauthorized":   unlock the phone and tap Allow.
  echo Two devices:     unplug one of them.
  goto :failed
)

echo Building Balencio and putting it on your phone...
call gradlew.bat installPhone --console=plain -q
if errorlevel 1 (
  echo.
  echo It did not build or install. The reason is written above.
  goto :failed
)

echo Getting it ready to run at full speed...
"%ADB%" shell cmd package compile -m speed -f com.balencio.app >nul 2>&1
"%ADB%" shell monkey -p com.balencio.app -c android.intent.category.LAUNCHER 1 >nul 2>&1
echo Done. Balencio is open on your phone.
timeout /t 4 >nul
exit /b 0

:failed
echo.
pause
exit /b 1
