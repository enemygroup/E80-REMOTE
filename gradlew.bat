@echo off
setlocal
set VERSION=8.10.2
where gradle >nul 2>nul
if %ERRORLEVEL% EQU 0 (
  gradle %*
  exit /b %ERRORLEVEL%
)
if "%GRADLE_USER_HOME%"=="" set GRADLE_USER_HOME=%USERPROFILE%\.gradle
set DIST=%GRADLE_USER_HOME%\e80-bootstrap\gradle-%VERSION%
set BIN=%DIST%\bin\gradle.bat
if not exist "%BIN%" (
  if not exist "%GRADLE_USER_HOME%\e80-bootstrap" mkdir "%GRADLE_USER_HOME%\e80-bootstrap"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$u='https://services.gradle.org/distributions/gradle-%VERSION%-bin.zip'; $z='%GRADLE_USER_HOME%\e80-bootstrap\gradle-%VERSION%-bin.zip'; Invoke-WebRequest $u -OutFile $z; Expand-Archive -Force $z '%GRADLE_USER_HOME%\e80-bootstrap'"
  if errorlevel 1 exit /b 1
)
call "%BIN%" %*
exit /b %ERRORLEVEL%
