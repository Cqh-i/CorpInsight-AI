@echo off
set JAVA_HOME=E:\app\jdks\openjdk-21
set PATH=%JAVA_HOME%\bin;%PATH%

echo Using JAVA_HOME: %JAVA_HOME%
java -version

cd /d "%~dp0backend"

REM Load environment variables from .env if present
if exist .env (
    echo Loading .env ...
    for /f "usebackq tokens=1,* delims==" %%A in (".env") do (
        REM Skip comment lines starting with #
        echo %%A | findstr /b "#" >nul || set "%%A=%%B"
    )
)

call mvnw.cmd spring-boot:run
