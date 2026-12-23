@echo off
setlocal
if not defined JAVA_HOME if exist "C:\Program Files\Java\jdk-23\bin\java.exe" set "JAVA_HOME=C:\Program Files\Java\jdk-23"
cd /d "%~dp0"
if not exist target\rewind-0.1.0.jar (
  call Test.cmd
  if errorlevel 1 exit /b 1
)
echo Open http://127.0.0.1:8080 after startup. Press Ctrl+C to stop.
if defined JAVA_HOME (
  "%JAVA_HOME%\bin\java.exe" -jar target\rewind-0.1.0.jar
) else (
  java -jar target\rewind-0.1.0.jar
)
pause
