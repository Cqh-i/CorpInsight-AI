@echo off
set JAVA_HOME=E:\app\jdks\openjdk-21
set PATH=%JAVA_HOME%\bin;%PATH%

echo Using JAVA_HOME: %JAVA_HOME%
java -version

cd /d "%~dp0backend"
call mvnw.cmd spring-boot:run
