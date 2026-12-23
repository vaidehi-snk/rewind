@echo off
setlocal
cd /d "%~dp0"
if not defined JAVA_HOME if exist "C:\Program Files\Java\jdk-23\bin\java.exe" set "JAVA_HOME=C:\Program Files\Java\jdk-23"
if exist "..\..\work\apache-maven-3.9.9\bin\mvn.cmd" (
  call "..\..\work\apache-maven-3.9.9\bin\mvn.cmd" -o "-Dmaven.repo.local=%CD%\..\..\work\repository" package
) else (
  call mvn package
)
exit /b %errorlevel%
