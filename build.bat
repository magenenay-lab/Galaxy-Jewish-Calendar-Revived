@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
set "LOG=build-log.txt"
echo ===== BUILD START %DATE% %TIME% =====> "%LOG%"

rem --- find a JDK (Gradle 9 needs Java 17+) ---
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" goto :havejava
for %%D in (
  "%ProgramFiles%\Android\Android Studio\jbr"
  "%ProgramFiles%\Android\Android Studio1\jbr"
  "%LOCALAPPDATA%\Programs\Android Studio\jbr"
  "%ProgramFiles%\Java\jdk-21"
  "%ProgramFiles%\Java\jdk-17"
) do (
  if exist "%%~D\bin\java.exe" set "JAVA_HOME=%%~D" & goto :havejava
)
where java >nul 2>&1 && (for /f "delims=" %%J in ('where java') do set "JAVA_HOME=%%~dpJ.." )
:havejava

rem --- Android SDK location (gradle reads ANDROID_SDK_ROOT if no local.properties) ---
if not defined ANDROID_SDK_ROOT set "ANDROID_SDK_ROOT=%LOCALAPPDATA%\Android\Sdk"
set "ANDROID_HOME=%ANDROID_SDK_ROOT%"

echo JAVA_HOME=%JAVA_HOME%>> "%LOG%"
echo ANDROID_SDK_ROOT=%ANDROID_SDK_ROOT%>> "%LOG%"
"%JAVA_HOME%\bin\java.exe" -version >> "%LOG%" 2>&1
echo(>> "%LOG%"

if not exist "%ANDROID_SDK_ROOT%\platform-tools" if not exist "%ANDROID_SDK_ROOT%\platforms" (
  echo WARNING: no Android SDK found at %ANDROID_SDK_ROOT% >> "%LOG%"
)

echo Running gradlew assembleDebug ... (first run downloads Gradle + libraries) >> "%LOG%"
call gradlew.bat --no-daemon --stacktrace assembleDebug >> "%LOG%" 2>&1
set "RC=%ERRORLEVEL%"
echo(>> "%LOG%"
echo EXITCODE=%RC%>> "%LOG%"

set "APK=app\build\outputs\apk\debug\app-debug.apk"
if exist "%APK%" (
  copy /y "%APK%" "luach-magen-einai.apk" >nul
  echo APK_COPIED=luach-magen-einai.apk>> "%LOG%"
) else (
  echo APK_MISSING>> "%LOG%"
)
echo ===== BUILD DONE rc=%RC% =====>> "%LOG%"

echo.
echo ============================================================
if "%RC%"=="0" (echo   BUILD OK - luach-magen-einai.apk is ready) else (echo   BUILD FAILED rc=%RC% - see build-log.txt)
echo ============================================================
pause
