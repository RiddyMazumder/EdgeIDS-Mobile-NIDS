@echo off
setlocal enabledelayedexpansion

echo ==========================================================
echo    EdgeIDS: Build, Align, Install, and Launch on Phone
echo ==========================================================

if not defined JAVA_HOME (
    if exist "C:\Program Files\Android\Android Studio\jbr" (
        set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
        set "PATH=!JAVA_HOME!\bin;!PATH!"
    )
)

echo [1/4] Building Release APK...
call gradlew.bat assembleRelease
if %ERRORLEVEL% neq 0 (
    echo [ERROR] Build failed!
    pause
    exit /b %ERRORLEVEL%
)

echo.
echo [2/4] Detecting connected target ADB device...
for /f "tokens=1" %%m in ('adb devices ^| findstr "_adb-tls-connect"') do (
    adb disconnect %%m >nul 2>&1
)

set TARGET_DEVICE=
for /f "tokens=1" %%d in ('adb devices ^| findstr /r "[0-9][0-9]*\.[0-9][0-9]*\.[0-9][0-9]*\.[0-9][0-9]*:[0-9][0-9]*"') do (
    if not defined TARGET_DEVICE set TARGET_DEVICE=%%d
)

if not defined TARGET_DEVICE (
    for /f "skip=1 tokens=1" %%d in ('adb devices ^| findstr /v "List"') do (
        if not defined TARGET_DEVICE (
            set val=%%d
            if not "!val!"=="" set TARGET_DEVICE=!val!
        )
    )
)

if not defined TARGET_DEVICE (
    echo [ERROR] No connected device found! Please connect via adb connect first.
    pause
    exit /b 1
)

echo [TARGET] Using device: %TARGET_DEVICE%
set ANDROID_SERIAL=%TARGET_DEVICE%

echo.
echo [3/4] Installing APK onto phone via Wireless / USB ADB...
adb -s %TARGET_DEVICE% install -r app\build\outputs\apk\release\app-release.apk
if %ERRORLEVEL% neq 0 (
    echo [ERROR] Installation failed!
    pause
    exit /b %ERRORLEVEL%
)

echo.
echo [4/4] Launching EdgeIDS MainActivity on %TARGET_DEVICE%...
adb -s %TARGET_DEVICE% shell am start -n com.research.edgeids/.MainActivity

echo.
echo ==========================================================
echo [SUCCESS] EdgeIDS deployed and active on %TARGET_DEVICE%!
echo ==========================================================
echo.
pause
